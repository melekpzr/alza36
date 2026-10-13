package com.hatirla.shared.error;

/** Özellik şu an kullanılamıyor (ör. AI yapılandırılmamış). HTTP 503'e çevrilir. */
public class FeatureUnavailableException extends RuntimeException {

    public FeatureUnavailableException(String message) {
        super(message);
    }
}
