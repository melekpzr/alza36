package com.hatirla.shared.error;

/** Bu soru tipi için istenen işlem henüz yok (ör. açık uçlu cevap puanlama). HTTP 501'e çevrilir. */
public class UnsupportedQuestionTypeException extends RuntimeException {

    public UnsupportedQuestionTypeException(String message) {
        super(message);
    }
}
