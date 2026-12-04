package com.alza36.api.learning;

import com.alza36.model.learning.AnswerResult;
import com.alza36.model.learning.DailySet;
import com.alza36.service.learning.AnswerService;
import com.alza36.service.learning.DailySetService;
import com.alza36.shared.web.CurrentUser;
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
    LearningController(DailySetService dailySets, AnswerService answers) {
        this.dailySets = dailySets;
        this.answers = answers;
    }

    @GetMapping("/fields/{fieldId}/daily-set")
    DailySet today(CurrentUser user, @PathVariable UUID fieldId) {
        return dailySets.today(user.id(), fieldId);
    }

    @PostMapping("/answers")
    AnswerResult answer(CurrentUser user, @Valid @RequestBody AnswerRequest request) {
        return answers.submit(user.id(), request.questionId(), request.answer());
    }
}
