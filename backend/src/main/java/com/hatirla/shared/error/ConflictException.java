package com.hatirla.shared.error;

/** İstek geçerli ama şu anki durumda yapılamaz (ör. cevaplanmamış soru için anlatım). HTTP 409'a çevrilir. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
