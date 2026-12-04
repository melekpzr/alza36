package com.alza36.shared.json;

import com.alza36.shared.message.LogMessage;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.List;

/** Text lists stored in JSONB columns (question options, proposed topics). */
@Component
public class StringListJson {

    private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() {};

    private final ObjectMapper json;

    StringListJson(ObjectMapper json) {
        this.json = json;
    }

    public String write(List<String> values) {
        if (values == null) {
            return null;
        }
        try {
            return json.writeValueAsString(values);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException(LogMessage.JSON_LIST_WRITE_FAILED.format(), e);
        }
    }

    public List<String> read(String value) {
        if (value == null) {
            return List.of();
        }
        try {
            return json.readValue(value, STRING_LIST);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(LogMessage.JSON_LIST_CORRUPT.format(value), e);
        }
    }
}
