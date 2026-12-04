package com.alza36.service.learning;

import com.alza36.model.learning.Progress;
import com.alza36.service.learning.internal.ProgressRepository;
import com.alza36.service.learning.internal.Streaks;
import com.alza36.service.user.UserCalendar;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** The progress screen: streak, the last week and accuracy per field. */
@Service
public class ProgressService {

    private static final int WEEK_DAYS = 7;

    private final ProgressRepository progress;
    private final UserCalendar calendar;

    ProgressService(ProgressRepository progress, UserCalendar calendar) {
        this.progress = progress;
        this.calendar = calendar;
    }

    public Progress of(UUID userId) {
        LocalDate today = calendar.today(userId);
        List<LocalDate> activeDays = progress.activeDays(userId);
        ProgressRepository.Totals totals = progress.totals(userId);
        return new Progress(Streaks.current(activeDays, today), activeDays.contains(today),
                Streaks.longest(activeDays), totals.answered(), totals.correct(),
                week(userId, today), progress.fields(userId));
    }

    private List<Progress.Day> week(UUID userId, LocalDate today) {
        LocalDate from = today.minusDays(WEEK_DAYS - 1L);
        Map<LocalDate, Progress.Day> answered = progress.days(userId, from).stream()
                .collect(Collectors.toMap(Progress.Day::date, Function.identity()));
        return Stream.iterate(from, day -> !day.isAfter(today), day -> day.plusDays(1))
                .map(day -> answered.getOrDefault(day, new Progress.Day(day, 0, 0)))
                .toList();
    }
}
