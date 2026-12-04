package com.alza36.api.curation;

import com.alza36.model.curation.AcceptedField;
import com.alza36.model.curation.FieldProposal;
import com.alza36.service.curation.FieldProposalService;
import com.alza36.shared.message.ErrorMessage;
import com.alza36.shared.web.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/field-proposals")
class FieldProposalController {

    private static final int MIN_REQUEST_LENGTH = 2;
    private static final int MAX_REQUEST_LENGTH = 80;
    private static final int MAX_TOPICS = 12;

    record ProposeRequest(@NotBlank @Size(min = MIN_REQUEST_LENGTH, max = MAX_REQUEST_LENGTH,
            message = ErrorMessage.Codes.FIELD_REQUEST_LENGTH) String request) {}

    record AcceptRequest(@NotNull @Size(max = MAX_TOPICS) List<String> topics) {}

    private final FieldProposalService proposals;

    FieldProposalController(FieldProposalService proposals) {
        this.proposals = proposals;
    }

    @PostMapping
    FieldProposal propose(CurrentUser user, @Valid @RequestBody ProposeRequest body) {
        return proposals.propose(user.id(), body.request().trim());
    }

    @PostMapping("/{proposalId}/accept")
    AcceptedField accept(CurrentUser user, @PathVariable UUID proposalId, @Valid @RequestBody AcceptRequest body) {
        return proposals.accept(user.id(), proposalId, body.topics());
    }
}
