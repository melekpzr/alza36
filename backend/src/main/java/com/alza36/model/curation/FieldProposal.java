package com.alza36.model.curation;

import com.alza36.model.catalog.FieldInfo;

import java.util.List;
import java.util.UUID;

/**
 * The AI's proposal for a field request.
 *
 * @param existingFieldId the matching field when the status is EXISTING
 * @param reason          the explanation shown to the user when the status is REJECTED
 */
public record FieldProposal(UUID id, Status status, String name, String description, List<String> topics,
                            UUID existingFieldId, String reason) {

    public enum Status { NEW, EXISTING, REJECTED }

    public static FieldProposal newField(UUID id, String name, String description, List<String> topics) {
        return new FieldProposal(id, Status.NEW, name, description, topics, null, null);
    }

    /** A field the user already has; accepting it subscribes to all of its topics. */
    public static FieldProposal existing(UUID id, FieldInfo field) {
        return new FieldProposal(id, Status.EXISTING, field.name(), field.description(), List.of(), field.id(), null);
    }

    public static FieldProposal rejected(UUID id, String reason) {
        return new FieldProposal(id, Status.REJECTED, null, null, List.of(), null, reason);
    }
}
