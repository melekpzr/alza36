package com.hatirla.learning.web;

import com.hatirla.learning.PlacementQuiz;
import com.hatirla.learning.PlacementService;
import com.hatirla.learning.SubscriptionService;
import com.hatirla.learning.TopicLevel;
import com.hatirla.learning.TopicSubscription;
import com.hatirla.shared.web.CurrentUser;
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

/** Konu seçimi ve seviye testi. */
@RestController
@RequestMapping("/api")
class TopicsController {

    record SubscriptionRequest(@NotNull @Size(max = 50) List<UUID> topicIds) {}

    record PlacementAnswer(@NotNull UUID questionId, @NotBlank String answer) {}

    record PlacementRequest(@NotNull @Size(max = 20) List<@Valid PlacementAnswer> answers) {}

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
                .map(a -> new PlacementService.Answer(a.questionId(), a.answer()))
                .toList());
    }
}
