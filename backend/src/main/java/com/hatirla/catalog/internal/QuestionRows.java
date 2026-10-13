package com.hatirla.catalog.internal;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hatirla.catalog.Question;
import com.hatirla.catalog.QuestionType;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

/** question tablosu satırı ↔ {@link Question} dönüşümü; şıklar JSONB olarak saklanır. */
@Component
public class QuestionRows {

    private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() {};

    private final ObjectMapper json;

    QuestionRows(ObjectMapper json) {
        this.json = json;
    }

    public Question map(ResultSet rs, int rowNum) throws SQLException {
        return new Question(
                rs.getObject("id", UUID.class),
                rs.getObject("topic_id", UUID.class),
                QuestionType.valueOf(rs.getString("type")),
                rs.getInt("difficulty"),
                rs.getString("prompt"),
                optionsFromJson(rs.getString("options")),
                rs.getString("correct_answer"),
                rs.getString("explanation"));
    }

    public String optionsToJson(List<String> options) {
        if (options == null) {
            return null;
        }
        try {
            return json.writeValueAsString(options);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Şıklar JSON'a çevrilemedi", e);
        }
    }

    private List<String> optionsFromJson(String value) {
        if (value == null) {
            return List.of();
        }
        try {
            return json.readValue(value, STRING_LIST);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Bozuk şık verisi: " + value, e);
        }
    }
}
