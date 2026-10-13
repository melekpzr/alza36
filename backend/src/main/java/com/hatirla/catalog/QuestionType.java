package com.hatirla.catalog;

public enum QuestionType {
    MULTIPLE_CHOICE,
    TRUE_FALSE,
    /** "Sipariş servisi çöktü, ne yaparsın?" tarzı; şıklı ya da açık uçlu olabilir. */
    SCENARIO,
    /** Cevabı AI puanlar (sonraki adım). */
    OPEN_ENDED;

    /** Cevabı birebir karşılaştırılarak kontrol edilebilen tipler. */
    public boolean isAutoGradable() {
        return this == MULTIPLE_CHOICE || this == TRUE_FALSE;
    }
}
