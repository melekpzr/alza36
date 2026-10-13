package com.hatirla.user;

import com.hatirla.shared.error.NotFoundException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

/**
 * "Bugün" kullanıcının kendi saat dilimine göredir: İstanbul'da gece 00:30 iken
 * Londra'daki kullanıcı için hâlâ dün. Günlük set, cevap ve tekrar tarihleri bu
 * sınıftan alınır; saat dilimi başka hiçbir yerde sabit yazılmaz.
 */
@Service
public class UserCalendar {

    private final JdbcClient jdbc;
    private final Clock clock;

    UserCalendar(JdbcClient jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    public ZoneId zoneOf(UUID userId) {
        return jdbc.sql("SELECT time_zone FROM app_user WHERE id = :id")
                .param("id", userId)
                .query(String.class)
                .optional()
                .map(ZoneId::of)
                .orElseThrow(() -> new NotFoundException("Kullanıcı", userId));
    }

    public LocalDate today(UUID userId) {
        return LocalDate.now(clock.withZone(zoneOf(userId)));
    }

    /** Kullanıcının bugününün başladığı an; "bugün kaç kez yaptı?" gibi sayımlar için. */
    public Instant startOfToday(UUID userId) {
        ZoneId zone = zoneOf(userId);
        return LocalDate.now(clock.withZone(zone)).atStartOfDay(zone).toInstant();
    }
}
