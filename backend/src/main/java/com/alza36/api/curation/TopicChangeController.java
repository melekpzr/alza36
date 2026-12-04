package com.alza36.api.curation;

import com.alza36.model.catalog.Topic;
import com.alza36.service.curation.TopicChangeService;
import com.alza36.shared.web.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Replacing a topic with another subject; the AI checks that it fits the field first. */
@RestController
class TopicChangeController {

    /** The frontend limits the input to the same length. */
    private static final int MAX_REQUEST_LENGTH = 100;

    record ChangeRequest(@NotBlank @Size(max = MAX_REQUEST_LENGTH) String name) {}

    private final TopicChangeService changes;

    TopicChangeController(TopicChangeService changes) {
        this.changes = changes;
    }

    @PutMapping("/api/topics/{topicId}")
    Topic change(CurrentUser user, @PathVariable UUID topicId, @Valid @RequestBody ChangeRequest request) {
        return changes.change(user.id(), topicId, request.name());
    }
}
