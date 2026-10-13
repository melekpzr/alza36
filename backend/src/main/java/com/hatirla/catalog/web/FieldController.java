package com.hatirla.catalog.web;

import com.hatirla.catalog.TopicDirectory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
class FieldController {

    private final TopicDirectory directory;

    FieldController(TopicDirectory directory) {
        this.directory = directory;
    }

    @GetMapping("/api/fields")
    List<TopicDirectory.Field> fields() {
        return directory.fields();
    }
}
