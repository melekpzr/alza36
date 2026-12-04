package com.alza36.service.catalog;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SlugsTest {

    @Test
    void turnsTurkishLettersIntoPlainLatin() {
        assertThat(Slugs.of("Çocuk Gelişimi")).isEqualTo("cocuk-gelisimi");
        assertThat(Slugs.of("Işık ve Gölge")).isEqualTo("isik-ve-golge");
        assertThat(Slugs.of("İstatistik")).isEqualTo("istatistik");
    }

    @Test
    void collapsesPunctuationAndSpaces() {
        assertThat(Slugs.of("  Bilişsel Gelişim (Piaget)  ")).isEqualTo("bilissel-gelisim-piaget");
        assertThat(Slugs.of("Sosyal--Duygusal / Gelişim")).isEqualTo("sosyal-duygusal-gelisim");
    }

    @Test
    void keepsLanguagesThatDifferOnlyBySymbolsApart() {
        assertThat(Slugs.of("C#")).isEqualTo("csharp");
        assertThat(Slugs.of("C++")).isEqualTo("cplusplus");
        assertThat(Slugs.of("C")).isEqualTo("c");
    }

    @Test
    void isNeverLongerThanSixty() {
        assertThat(Slugs.of("a ".repeat(80)).length()).isLessThanOrEqualTo(60);
    }
}
