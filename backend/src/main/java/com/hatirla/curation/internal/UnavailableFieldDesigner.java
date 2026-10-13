package com.hatirla.curation.internal;

import com.hatirla.shared.error.FeatureUnavailableException;

import java.util.List;

/** AI yapılandırılmamışken kullanılır. */
class UnavailableFieldDesigner implements FieldDesigner {

    @Override
    public FieldDesign design(String request, List<String> existingFields) {
        throw new FeatureUnavailableException("Yeni alan eklemek şu an mümkün değil. Mevcut alanlardan seçebilirsin.");
    }
}
