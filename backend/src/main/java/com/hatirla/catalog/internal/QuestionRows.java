package com.hatirla.catalog.internal;

import com.hatirla.catalog.Question;
import com.hatirla.catalog.QuestionType;
import com.hatirla.shared.json.StringListJson;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

/** question tablosu satırı ↔ {@link Question} dönüşümü; şıklar JSONB olarak saklanır. */
@Component
public class QuestionRows {

    private final StringListJson json;

    QuestionRows(StringListJson json) {
        this.json = json;
    }

    public Question map(ResultSet rs, int rowNum) throws SQLException {
        return new Question(
                rs.getObject("id", UUID.class),
                rs.getObject("topic_id", UUID.class),
                QuestionType.valueOf(rs.getString("type")),
                rs.getInt("difficulty"),
                rs.getString("prompt"),
                json.read(rs.getString("options")),
                rs.getString("correct_answer"),
                rs.getString("explanation"));
    }

    public String optionsToJson(List<String> options) {
        return json.write(options);
    }
}
