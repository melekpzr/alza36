package com.hatirla.curation;

import com.hatirla.catalog.AnswerText;
import com.hatirla.catalog.FieldRegistry;
import com.hatirla.catalog.Slugs;
import com.hatirla.catalog.TopicDirectory;
import com.hatirla.catalog.TopicDirectory.FieldInfo;
import com.hatirla.curation.FieldProposal.Status;
import com.hatirla.curation.internal.CurationProperties;
import com.hatirla.curation.internal.FieldDesign;
import com.hatirla.curation.internal.FieldDesignCheck;
import com.hatirla.curation.internal.FieldDesigner;
import com.hatirla.curation.internal.FieldProposalRepository;
import com.hatirla.learning.SubscriptionService;
import com.hatirla.shared.error.ConflictException;
import com.hatirla.shared.error.NotFoundException;
import com.hatirla.shared.quota.DailyQuota;
import com.hatirla.user.UserCalendar;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Kullanıcının kendi alanını istemesi: öneri al, onayla. */
@Service
public class FieldProposalService {

    private final FieldDesigner designer;
    private final FieldProposalRepository proposals;
    private final TopicDirectory directory;
    private final FieldRegistry registry;
    private final SubscriptionService subscriptions;
    private final UserCalendar calendar;
    private final DailyQuota quota;

    FieldProposalService(FieldDesigner designer, FieldProposalRepository proposals, TopicDirectory directory,
                         FieldRegistry registry, SubscriptionService subscriptions, UserCalendar calendar,
                         CurationProperties properties) {
        this.designer = designer;
        this.proposals = proposals;
        this.directory = directory;
        this.registry = registry;
        this.subscriptions = subscriptions;
        this.calendar = calendar;
        this.quota = new DailyQuota(properties.dailyRequests(),
                "Bugünkü yeni alan isteği hakkın doldu. Yarın yeniden deneyebilir ya da mevcut alanlardan seçebilirsin.");
    }

    /** İsteği AI'a değerlendirtir ve öneriyi saklar. Reddedilen istekler de hakkı kullanır. */
    @Transactional
    public FieldProposal propose(UUID userId, String request) {
        quota.ensureAvailable(proposals.countSince(userId, calendar.startOfToday(userId)));
        FieldDesign design = FieldDesignCheck.check(designer.design(request, directory.fieldNames()));
        FieldProposal proposal = toProposal(design);
        proposals.save(userId, request, proposal);
        return proposal;
    }

    /**
     * Öneriyi kabul eder. Yeni alan için yalnızca önerideki konulardan seçilenler oluşturulur;
     * mevcut alan için tüm konularına abone olunur ve seviye testi gerekir.
     */
    @Transactional
    public AcceptedField accept(UUID userId, UUID proposalId, List<String> selectedTopics) {
        FieldProposal proposal = proposals.find(userId, proposalId)
                .filter(stored -> stored.acceptedFieldId() == null)
                .orElseThrow(() -> new NotFoundException("Bekleyen öneri", proposalId))
                .proposal();

        return switch (proposal.status()) {
            case REJECTED -> throw new ConflictException("Reddedilen bir öneri eklenemez.");
            case EXISTING -> acceptExisting(userId, proposal);
            case NEW -> acceptNew(userId, proposal, selectedTopics);
        };
    }

    private AcceptedField acceptExisting(UUID userId, FieldProposal proposal) {
        FieldInfo field = directory.field(proposal.existingFieldId());
        subscriptions.addForPlacement(userId, directory.topicIdsOf(field.id()));
        proposals.markAccepted(proposal.id(), field.id());
        return new AcceptedField(field.id(), field.name(), true);
    }

    private AcceptedField acceptNew(UUID userId, FieldProposal proposal, List<String> selectedTopics) {
        List<String> topics = proposal.topics().stream()
                .filter(t -> selectedTopics.stream().anyMatch(s -> AnswerText.same(s, t)))
                .toList();
        if (topics.isEmpty()) {
            throw new ConflictException("En az bir konu seç.");
        }
        Optional<FieldRegistry.CreatedField> created =
                registry.create(proposal.name(), proposal.description(), userId, topics);
        if (created.isEmpty()) {
            // Bu arada aynı adla bir alan oluşturuldu: onu kullan
            FieldInfo existing = directory.fieldBySlug(Slugs.of(proposal.name())).orElseThrow();
            subscriptions.addForPlacement(userId, directory.topicIdsOf(existing.id()));
            proposals.markAccepted(proposal.id(), existing.id());
            return new AcceptedField(existing.id(), existing.name(), true);
        }
        FieldRegistry.CreatedField field = created.get();
        subscriptions.addWithoutPlacement(userId, field.topicIds());
        proposals.markAccepted(proposal.id(), field.field().id());
        return new AcceptedField(field.field().id(), field.field().name(), false);
    }

    /**
     * AI kararını katalogla karşılaştırır: "yeni" dediği alan aynı kısa adla zaten varsa mevcut
     * sayılır; "mevcut" dediği alan bulunamazsa istek reddedilir.
     */
    private FieldProposal toProposal(FieldDesign design) {
        UUID id = UUID.randomUUID();
        return switch (design.verdict()) {
            case REJECTED -> new FieldProposal(id, Status.REJECTED, null, null, List.of(), null, design.reason());
            case EXISTING -> directory.fieldByName(design.existingField())
                    .map(f -> existing(id, f))
                    .orElseGet(() -> new FieldProposal(id, Status.REJECTED, null, null, List.of(), null,
                            "Benzer bir alan bulduk ama eşleştiremedik. Alanın adını farklı yazmayı dener misin?"));
            case NEW -> directory.fieldBySlug(Slugs.of(design.name()))
                    .map(f -> existing(id, f))
                    .orElseGet(() -> new FieldProposal(id, Status.NEW, design.name(), design.description(),
                            design.topics(), null, null));
        };
    }

    private static FieldProposal existing(UUID id, FieldInfo field) {
        return new FieldProposal(id, Status.EXISTING, field.name(), field.description(), List.of(), field.id(), null);
    }
}
