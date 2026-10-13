package com.hatirla.tutoring.web;

import com.hatirla.shared.web.CurrentUser;
import com.hatirla.tutoring.Conversation;
import com.hatirla.tutoring.Depth;
import com.hatirla.tutoring.Explanation;
import com.hatirla.tutoring.TutoringService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/questions/{questionId}")
class TutoringController {

    static final int MAX_MESSAGE_LENGTH = 500;

    record AskRequest(@NotBlank @Size(max = MAX_MESSAGE_LENGTH) String message) {}

    private final TutoringService tutoring;

    TutoringController(TutoringService tutoring) {
        this.tutoring = tutoring;
    }

    @GetMapping("/explanations/{depth}")
    Explanation explanation(CurrentUser user, @PathVariable UUID questionId, @PathVariable Depth depth) {
        return tutoring.explain(user.id(), questionId, depth);
    }

    @GetMapping("/conversation")
    Conversation conversation(CurrentUser user, @PathVariable UUID questionId) {
        return tutoring.conversation(user.id(), questionId);
    }

    @PostMapping("/conversation")
    Conversation ask(CurrentUser user, @PathVariable UUID questionId, @Valid @RequestBody AskRequest request) {
        return tutoring.ask(user.id(), questionId, request.message().trim());
    }
}
