package com.hatirla.shared.error;

/** Kullanıcı bir kotayı doldurdu (ör. günlük takip sorusu hakkı). HTTP 429'a çevrilir. */
public class LimitExceededException extends RuntimeException {

    public LimitExceededException(String message) {
        super(message);
    }
}
