package com.alza36.service.notification;

import com.alza36.model.notification.PushMessage;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class DailyMessagesTest {

    private final UUID fieldId = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Test
    void titleIsTheFieldAndTapOpensThatField() {
        PushMessage m = DailyMessages.dailySet(fieldId, "Mikroservis Mimarisi", 5);
        assertThat(m.title()).isEqualTo("Mikroservis Mimarisi");
        assertThat(m.body()).isEqualTo("5 soru hazır, yaklaşık 3 dakika.");
        assertThat(m.url()).isEqualTo("/#/alan/" + fieldId);
    }

    @Test
    void eachFieldHasItsOwnTagSoNotificationsDoNotReplaceEachOther() {
        PushMessage a = DailyMessages.dailySet(fieldId, "A", 3);
        PushMessage b = DailyMessages.dailySet(UUID.randomUUID(), "B", 3);
        assertThat(a.tag()).isNotEqualTo(b.tag());
    }

    @Test
    void withoutReadyQuestionsTellsThemToOpenTheField() {
        assertThat(DailyMessages.dailySet(fieldId, "A", 0).body())
                .isEqualTo("Bugünün soruları seni bekliyor. Açtığında birkaç dakikada hazırlanır.");
    }

    @Test
    void neverPromisesLessThanAMinute() {
        assertThat(DailyMessages.dailySet(fieldId, "A", 1).body()).contains("yaklaşık 1 dakika");
    }
}
