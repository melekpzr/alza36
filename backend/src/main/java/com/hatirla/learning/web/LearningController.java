package com.hatirla.learning.web;

import com.hatirla.learning.AnswerResult;
import com.hatirla.learning.AnswerService;
import com.hatirla.learning.DailySet;
import com.hatirla.learning.DailySetService;
import com.hatirla.shared.web.CurrentUser;
import com.hatirla.user.UserCalendar;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api")
class LearningController {

    record AnswerRequest(@NotNull UUID questionId, @NotBlank String answer) {}

    private final DailySetService dailySets;
    private final AnswerService answers;
    private final UserCalendar calendar;

    LearningController(DailySetService dailySets, AnswerService answers, UserCalendar calendar) {
        this.dailySets = dailySets;
        this.answers = answers;
        this.calendar = calendar;
    }

    @GetMapping("/fields/{fieldId}/daily-set")
    DailySet today(CurrentUser user, @PathVariable UUID fieldId) {
        return dailySets.getOrCreate(user.id(), fieldId, calendar.today(user.id()));
    }

    @PostMapping("/answers")
    AnswerResult answer(CurrentUser user, @Valid @RequestBody AnswerRequest request) {
        return answers.submit(user.id(), request.questionId(), request.answer());
    }
}
