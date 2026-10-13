package com.hatirla.curation.web;

import com.hatirla.curation.AcceptedField;
import com.hatirla.curation.FieldProposal;
import com.hatirla.curation.FieldProposalService;
import com.hatirla.shared.web.CurrentUser;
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

    record ProposeRequest(@NotBlank @Size(min = 2, max = 80) String request) {}

    record AcceptRequest(@NotNull @Size(max = 12) List<String> topics) {}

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
