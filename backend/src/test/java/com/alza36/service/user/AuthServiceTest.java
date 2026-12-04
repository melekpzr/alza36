package com.alza36.service.user;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AuthServiceTest {

    @Test
    void keepsRegionTimeZoneFromBrowser() {
        assertThat(AuthService.zoneOrDefault("Europe/London")).isEqualTo("Europe/London");
        assertThat(AuthService.zoneOrDefault(" America/New_York ")).isEqualTo("America/New_York");
    }

    @Test
    void fallsBackForMissingInvalidOrFixedOffsetZones() {
        assertThat(AuthService.zoneOrDefault(null)).isEqualTo("Europe/Istanbul");
        assertThat(AuthService.zoneOrDefault("")).isEqualTo("Europe/Istanbul");
        assertThat(AuthService.zoneOrDefault("Mars/Olympus")).isEqualTo("Europe/Istanbul");
        assertThat(AuthService.zoneOrDefault("+03:00")).isEqualTo("Europe/Istanbul");
    }
}
