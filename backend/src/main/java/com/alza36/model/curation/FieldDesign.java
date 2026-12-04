package com.alza36.model.curation;

import com.alza36.model.curation.FieldProposal.Status;

import java.util.List;

/** The AI's output format (Spring AI derives a JSON schema from it). */
public record FieldDesign(Status verdict, String name, String description, List<String> topics,
                          String existingField, String reason) {

    public static FieldDesign rejected(String reason) {
        return new FieldDesign(Status.REJECTED, null, null, List.of(), null, reason);
    }
}
