package com.alza36.api.learning;

import com.alza36.model.learning.PlacementAnswer;
import com.alza36.model.learning.PlacementQuiz;
import com.alza36.model.learning.TopicLevel;
import com.alza36.model.learning.TopicSubscription;
import com.alza36.service.learning.PlacementService;
import com.alza36.service.learning.SubscriptionService;
import com.alza36.shared.message.ErrorMessage;
import com.alza36.shared.web.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Topic selection and the placement quiz. */
@RestController
@RequestMapping("/api")
class TopicsController {

    private static final int MAX_SELECTED_TOPICS = 50;
    private static final int MAX_PLACEMENT_ANSWERS = 20;

    record SubscriptionRequest(@NotNull @Size(max = MAX_SELECTED_TOPICS, message = ErrorMessage.Codes.TOO_MANY_TOPICS)
                               List<UUID> topicIds) {}

    record PlacementAnswerRequest(@NotNull UUID questionId, @NotBlank String answer) {}

    record PlacementRequest(@NotNull @Size(max = MAX_PLACEMENT_ANSWERS) List<@Valid PlacementAnswerRequest> answers) {}

    private final SubscriptionService subscriptions;
    private final PlacementService placement;

    TopicsController(SubscriptionService subscriptions, PlacementService placement) {
        this.subscriptions = subscriptions;
        this.placement = placement;
    }

    @GetMapping("/subscriptions")
    List<TopicSubscription> subscriptions(CurrentUser user) {
        return subscriptions.list(user.id());
    }

    @PutMapping("/subscriptions")
    List<TopicSubscription> replace(CurrentUser user, @Valid @RequestBody SubscriptionRequest request) {
        return subscriptions.replace(user.id(), request.topicIds());
    }

    @GetMapping("/placement")
    PlacementQuiz placement(CurrentUser user) {
        return placement.quiz(user.id());
    }

    @PostMapping("/placement")
    List<TopicLevel> submitPlacement(CurrentUser user, @Valid @RequestBody PlacementRequest request) {
        return placement.submit(user.id(), request.answers().stream()
                .map(a -> new PlacementAnswer(a.questionId(), a.answer()))
                .toList());
    }
}
