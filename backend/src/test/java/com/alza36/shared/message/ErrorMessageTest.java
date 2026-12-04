package com.alza36.shared.message;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ErrorMessageTest {

    /** A constraint's message names its ErrorMessage through Codes; a typo there would silently fall back. */
    @Test
    void everyValidationCodeNamesAMessage() throws IllegalAccessException {
        List<Field> codes = Arrays.stream(ErrorMessage.Codes.class.getDeclaredFields())
                .filter(f -> Modifier.isStatic(f.getModifiers()))
                .toList();
        assertThat(codes).isNotEmpty();
        for (Field code : codes) {
            String value = (String) code.get(null);
            assertThat(value).isEqualTo(code.getName());
            assertThat(ErrorMessage.named(value)).isPresent();
        }
    }

    @Test
    void fillsPlaceholdersInOrder() {
        assertThat(ErrorMessage.FIELD_REQUEST_LENGTH.format(2, 80)).isEqualTo("Alan adı 2 ile 80 karakter arasında olmalı.");
        assertThat(ErrorMessage.FIELD_REQUEST_LENGTH.constraintAttributes()).containsExactly("min", "max");
    }
}
