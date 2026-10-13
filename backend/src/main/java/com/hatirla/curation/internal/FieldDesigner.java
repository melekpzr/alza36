package com.hatirla.curation.internal;

import java.util.List;

/** Alan isteğini değerlendirir. Gerçek uygulama: {@link LlmFieldDesigner}. */
public interface FieldDesigner {

    /** @param existingFields katalogdaki alan adları; aynı alan tekrar oluşturulmasın diye */
    FieldDesign design(String request, List<String> existingFields);
}
