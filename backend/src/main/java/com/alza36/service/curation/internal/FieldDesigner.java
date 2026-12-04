package com.alza36.service.curation.internal;

import com.alza36.model.curation.FieldDesign;

import java.util.List;

/** Assesses a field request. Real implementation: {@link LlmFieldDesigner}. */
public interface FieldDesigner {

    /** @param existingFields the user's field names, so the same field is not created twice */
    FieldDesign design(String request, List<String> existingFields);
}
