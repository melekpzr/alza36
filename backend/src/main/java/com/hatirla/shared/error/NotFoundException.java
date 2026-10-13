package com.hatirla.shared.error;

/** İstenen kayıt yok. HTTP 404'e çevrilir. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String what, Object id) {
        super(what + " bulunamadı: " + id);
    }
}
