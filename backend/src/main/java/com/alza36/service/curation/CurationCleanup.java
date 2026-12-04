package com.alza36.service.curation;

import com.alza36.model.catalog.TopicContentDeleting;
import com.alza36.service.curation.internal.FieldProposalRepository;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Before a field is deleted: the proposals that created or matched it stop pointing at it. */
@Component
class CurationCleanup {

    private final FieldProposalRepository proposals;

    CurationCleanup(FieldProposalRepository proposals) {
        this.proposals = proposals;
    }

    /** Runs synchronously inside the deleting transaction. */
    @EventListener
    void on(TopicContentDeleting event) {
        if (event.fieldGoes()) {
            proposals.forgetField(event.fieldId());
        }
    }
}
