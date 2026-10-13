package com.hatirla.tutoring.internal;

import com.hatirla.shared.error.LimitExceededException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DailyQuotaTest {

    private final DailyQuota quota = new DailyQuota(3, "doldu");

    @Test
    void countsDownAndNeverGoesNegative() {
        assertThat(quota.remaining(0)).isEqualTo(3);
        assertThat(quota.remaining(2)).isEqualTo(1);
        assertThat(quota.remaining(7)).isZero();
    }

    @Test
    void allowsUntilLimitThenRefusesWithMessage() {
        quota.ensureAvailable(2);
        assertThatThrownBy(() -> quota.ensureAvailable(3))
                .isInstanceOf(LimitExceededException.class)
                .hasMessageContaining("doldu");
    }
}
