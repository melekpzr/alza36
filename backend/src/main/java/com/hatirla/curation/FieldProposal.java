package com.hatirla.curation;

import java.util.List;
import java.util.UUID;

/**
 * AI'ın bir alan isteği için önerisi.
 *
 * @param existingFieldId status EXISTING ise eşleşen alan
 * @param reason          status REJECTED ise kullanıcıya gösterilecek açıklama
 */
public record FieldProposal(UUID id, Status status, String name, String description, List<String> topics,
                            UUID existingFieldId, String reason) {

    public enum Status { NEW, EXISTING, REJECTED }
}
