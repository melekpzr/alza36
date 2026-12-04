package com.alza36.api.catalog;

import com.alza36.service.catalog.QuestionLifecycle;
import com.alza36.shared.web.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
class QuestionFeedbackController {

    private final QuestionLifecycle lifecycle;

    QuestionFeedbackController(QuestionLifecycle lifecycle) {
        this.lifecycle = lifecycle;
    }

    @PostMapping("/api/questions/{id}/flag")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void flag(CurrentUser user, @PathVariable UUID id) {
        lifecycle.flag(user.id(), id);
    }
}
