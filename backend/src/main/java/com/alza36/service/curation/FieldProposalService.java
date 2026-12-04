package com.alza36.service.curation;

import com.alza36.model.catalog.AnswerText;
import com.alza36.model.catalog.CreatedField;
import com.alza36.model.catalog.FieldInfo;
import com.alza36.model.credit.AiPurpose;
import com.alza36.model.curation.AcceptedField;
import com.alza36.model.curation.FieldDesign;
import com.alza36.model.curation.FieldProposal;
import com.alza36.service.catalog.FieldRegistry;
import com.alza36.service.catalog.Slugs;
import com.alza36.service.catalog.TopicDirectory;
import com.alza36.service.credit.CreditService;
import com.alza36.service.curation.internal.CurationProperties;
import com.alza36.service.curation.internal.FieldDesignCheck;
import com.alza36.service.curation.internal.FieldDesigner;
import com.alza36.service.curation.internal.FieldProposalRepository;
import com.alza36.service.learning.SubscriptionService;
import com.alza36.service.user.UserCalendar;
import com.alza36.shared.error.ConflictException;
import com.alza36.shared.error.NotFoundException;
import com.alza36.shared.message.ErrorMessage;
import com.alza36.shared.quota.DailyQuota;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** A user requesting their own field: get a proposal, accept it. Fields are private; "existing" means the user's own field. */
@Service
public class FieldProposalService {

    private final FieldDesigner designer;
    private final FieldProposalRepository proposals;
    private final TopicDirectory directory;
    private final FieldRegistry registry;
    private final SubscriptionService subscriptions;
    private final UserCalendar calendar;
    private final CreditService credits;
    private final DailyQuota quota;
    private final int maxFields;

    FieldProposalService(FieldDesigner designer, FieldProposalRepository proposals, TopicDirectory directory,
                         FieldRegistry registry, SubscriptionService subscriptions, UserCalendar calendar,
                         CreditService credits, CurationProperties properties) {
        this.designer = designer;
        this.proposals = proposals;
        this.directory = directory;
        this.registry = registry;
        this.subscriptions = subscriptions;
        this.calendar = calendar;
        this.credits = credits;
        this.quota = new DailyQuota(properties.dailyRequests(), ErrorMessage.FIELD_REQUEST_LIMIT_REACHED);
        this.maxFields = properties.maxFieldsPerUser();
    }

    /**
     * Has the AI assess the request and stores the proposal. Rejected requests use up the allowance too.
     * No transaction: no database connection is held while the LLM call runs, and saving is a single INSERT.
     */
    public FieldProposal propose(UUID userId, String request) {
        ensureRoomForField(userId);
        quota.ensureAvailable(proposals.countSince(userId, calendar.startOfToday(userId)));
        List<String> fieldNames = directory.fieldNames(userId);
        FieldDesign design = FieldDesignCheck.check(
                credits.spend(userId, AiPurpose.FIELD_DESIGN, () -> designer.design(request, fieldNames)));
        FieldProposal proposal = toProposal(userId, design);
        proposals.save(userId, request, proposal);
        return proposal;
    }

    /**
     * Accepts the proposal. For a new field only the selected topics of the proposal are created; for a field the
     * user already has, all of its topics are subscribed and the placement quiz is needed.
     */
    @Transactional
    public AcceptedField accept(UUID userId, UUID proposalId, List<String> selectedTopics) {
        FieldProposal proposal = proposals.find(userId, proposalId)
                .filter(stored -> stored.acceptedFieldId() == null)
                .orElseThrow(() -> new NotFoundException(ErrorMessage.PENDING_PROPOSAL_NOT_FOUND, proposalId))
                .proposal();

        return switch (proposal.status()) {
            case REJECTED -> throw new ConflictException(ErrorMessage.PROPOSAL_REJECTED);
            case EXISTING -> acceptExisting(userId, proposal);
            case NEW -> acceptNew(userId, proposal, selectedTopics);
        };
    }

    private AcceptedField acceptExisting(UUID userId, FieldProposal proposal) {
        return acceptInto(userId, proposal, directory.field(proposal.existingFieldId()));
    }

    private AcceptedField acceptNew(UUID userId, FieldProposal proposal, List<String> selectedTopics) {
        List<String> topics = proposal.topics().stream()
                .filter(topic -> isSelected(topic, selectedTopics))
                .toList();
        if (topics.isEmpty()) {
            throw new ConflictException(ErrorMessage.NO_TOPIC_SELECTED);
        }
        ensureRoomForField(userId);
        Optional<CreatedField> created =
                registry.create(userId, proposal.name(), proposal.description(), topics);
        if (created.isEmpty()) {
            // A field with the same name was created in the meantime: use it
            return acceptInto(userId, proposal, directory.fieldBySlug(userId, Slugs.of(proposal.name())).orElseThrow());
        }
        CreatedField field = created.get();
        subscriptions.addWithoutPlacement(userId, field.topicIds());
        proposals.markAccepted(proposal.id(), field.field().id());
        return new AcceptedField(field.field().id(), field.field().name(), false);
    }

    /**
     * A user owns at most {@code maxFields} fields. Checked before asking the AI (so a request at the limit costs
     * nothing) and again before creating (a proposal made earlier may be accepted after the limit was reached).
     */
    private void ensureRoomForField(UUID userId) {
        if (directory.fieldCount(userId) >= maxFields) {
            throw new ConflictException(ErrorMessage.FIELD_LIMIT_REACHED, maxFields);
        }
    }

    /** Subscribes the user to all topics of a field that already exists; the placement quiz is needed. */
    private AcceptedField acceptInto(UUID userId, FieldProposal proposal, FieldInfo field) {
        subscriptions.addForPlacement(userId, directory.topicIdsOf(field.id()));
        proposals.markAccepted(proposal.id(), field.id());
        return new AcceptedField(field.id(), field.name(), true);
    }

    /** Topic names match the user's selection regardless of letter case and whitespace. */
    private static boolean isSelected(String topic, List<String> selectedTopics) {
        return selectedTopics.stream().anyMatch(selected -> AnswerText.same(selected, topic));
    }

    /**
     * Checks the AI's decision against the user's fields: a "new" field the user already has under the same slug
     * counts as existing; an "existing" field that cannot be found rejects the request.
     */
    private FieldProposal toProposal(UUID userId, FieldDesign design) {
        UUID id = UUID.randomUUID();
        return switch (design.verdict()) {
            case REJECTED -> FieldProposal.rejected(id, design.reason());
            case EXISTING -> directory.fieldByName(userId, design.existingField())
                    .map(f -> FieldProposal.existing(id, f))
                    .orElseGet(() -> FieldProposal.rejected(id, ErrorMessage.EXISTING_FIELD_NOT_MATCHED.format()));
            case NEW -> directory.fieldBySlug(userId, Slugs.of(design.name()))
                    .map(f -> FieldProposal.existing(id, f))
                    .orElseGet(() -> FieldProposal.newField(id, design.name(), design.description(), design.topics()));
        };
    }
}
