package com.alza36.service.curation.internal;

import com.alza36.model.curation.FieldDesign;
import com.alza36.shared.error.FeatureUnavailableException;
import com.alza36.shared.message.ErrorMessage;

import java.util.List;

/** Used while AI is not configured. */
class UnavailableFieldDesigner implements FieldDesigner {

    @Override
    public FieldDesign design(String request, List<String> existingFields) {
        throw new FeatureUnavailableException(ErrorMessage.FIELD_DESIGN_UNAVAILABLE);
    }
}
