package com.alza36.api.catalog;

import com.alza36.model.catalog.Field;
import com.alza36.service.catalog.FieldEditor;
import com.alza36.service.catalog.TopicDirectory;
import com.alza36.shared.web.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** The user's fields and topics: listing, deleting a field, deleting a topic. Replacing a topic is in curation. */
@RestController
class FieldController {

    private final TopicDirectory directory;
    private final FieldEditor editor;

    FieldController(TopicDirectory directory, FieldEditor editor) {
        this.directory = directory;
        this.editor = editor;
    }

    @GetMapping("/api/fields")
    List<Field> fields(CurrentUser user) {
        return directory.fields(user.id());
    }

    @DeleteMapping("/api/fields/{fieldId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteField(CurrentUser user, @PathVariable UUID fieldId) {
        editor.deleteField(user.id(), fieldId);
    }

    @DeleteMapping("/api/topics/{topicId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteTopic(CurrentUser user, @PathVariable UUID topicId) {
        editor.deleteTopic(user.id(), topicId);
    }
}
