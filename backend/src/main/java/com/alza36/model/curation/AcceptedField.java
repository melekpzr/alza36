package com.alza36.model.curation;

import java.util.UUID;

/**
 * Result of an accepted proposal.
 *
 * @param needsPlacement true if the field already has questions and the user should take the placement quiz;
 *                       a newly created field's questions are still being generated, so no quiz is possible
 */
public record AcceptedField(UUID fieldId, String name, boolean needsPlacement) {
}
