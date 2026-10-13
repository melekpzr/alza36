package com.hatirla.curation.internal;

import com.hatirla.curation.FieldProposal.Status;

import java.util.List;

/** AI'ın çıktı biçimi (Spring AI bu kayıttan JSON şeması türetir). */
public record FieldDesign(Status verdict, String name, String description, List<String> topics,
                          String existingField, String reason) {

    public static FieldDesign rejected(String reason) {
        return new FieldDesign(Status.REJECTED, null, null, List.of(), null, reason);
    }
}
