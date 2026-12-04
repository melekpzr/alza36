package com.alza36.service.user;

import com.alza36.service.user.internal.AccountRepository;
import com.alza36.shared.error.NotFoundException;
import com.alza36.shared.message.ErrorMessage;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

/**
 * "Today" follows the user's own time zone: at 00:30 in Istanbul it is still yesterday for a user in London.
 * Daily sets, answers and review dates take their date from this class; the time zone is hard-coded
 * nowhere else.
 */
@Service
public class UserCalendar {

    private final AccountRepository accounts;
    private final Clock clock;

    UserCalendar(AccountRepository accounts, Clock clock) {
        this.accounts = accounts;
        this.clock = clock;
    }

    public ZoneId zoneOf(UUID userId) {
        return accounts.timeZone(userId)
                .map(ZoneId::of)
                .orElseThrow(() -> new NotFoundException(ErrorMessage.USER_NOT_FOUND, userId));
    }

    public LocalDate today(UUID userId) {
        return today(zoneOf(userId));
    }

    /** The moment the user's today started; for counts such as "how many times today?". */
    public Instant startOfToday(UUID userId) {
        ZoneId zone = zoneOf(userId);
        return today(zone).atStartOfDay(zone).toInstant();
    }

    /** The moment the user's current month started; monthly allowances are counted from here. */
    public Instant startOfMonth(UUID userId) {
        ZoneId zone = zoneOf(userId);
        return today(zone).withDayOfMonth(1).atStartOfDay(zone).toInstant();
    }

    /** The first day of the user's next month, when monthly allowances start again. */
    public LocalDate firstOfNextMonth(UUID userId) {
        return today(zoneOf(userId)).withDayOfMonth(1).plusMonths(1);
    }

    private LocalDate today(ZoneId zone) {
        return LocalDate.now(clock.withZone(zone));
    }
}
