package com.alza36.service.curation.internal;

import com.alza36.model.curation.FieldProposal;
import com.alza36.model.curation.FieldProposal.Status;
import com.alza36.shared.json.StringListJson;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public class FieldProposalRepository {

    public record Stored(FieldProposal proposal, UUID acceptedFieldId) {}

    private final JdbcClient jdbc;
    private final StringListJson json;

    FieldProposalRepository(JdbcClient jdbc, StringListJson json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    public void save(UUID userId, String request, FieldProposal p) {
        jdbc.sql("""
                INSERT INTO field_proposal (id, user_id, request, verdict, name, description, topics,
                                            existing_field_id, reason)
                VALUES (:id, :u, :request, :verdict, :name, :description, CAST(:topics AS jsonb), :existing, :reason)
                """)
                .param("id", p.id()).param("u", userId).param("request", request)
                .param("verdict", p.status().name()).param("name", p.name()).param("description", p.description())
                .param("topics", json.write(p.topics())).param("existing", p.existingFieldId()).param("reason", p.reason())
                .update();
    }

    /** Only returns the user's own proposal. */
    public Optional<Stored> find(UUID userId, UUID proposalId) {
        return jdbc.sql("""
                SELECT id, verdict, name, description, topics, existing_field_id, reason, accepted_field_id
                  FROM field_proposal WHERE id = :id AND user_id = :u
                """)
                .param("id", proposalId).param("u", userId)
                .query((rs, n) -> new Stored(
                        new FieldProposal(rs.getObject("id", UUID.class), Status.valueOf(rs.getString("verdict")),
                                rs.getString("name"), rs.getString("description"), json.read(rs.getString("topics")),
                                rs.getObject("existing_field_id", UUID.class), rs.getString("reason")),
                        rs.getObject("accepted_field_id", UUID.class)))
                .optional();
    }

    /** Marks the proposal as accepted. False if it already was (a double click). */
    public boolean markAccepted(UUID proposalId, UUID fieldId) {
        return jdbc.sql("UPDATE field_proposal SET accepted_field_id = :f WHERE id = :id AND accepted_field_id IS NULL")
                .param("f", fieldId).param("id", proposalId)
                .update() == 1;
    }

    public int countSince(UUID userId, Instant since) {
        return jdbc.sql("SELECT count(*) FROM field_proposal WHERE user_id = :u AND created_at >= :since")
                .param("u", userId).param("since", Timestamp.from(since))
                .query(Integer.class)
                .single();
    }

    /** Proposals stay as history; they just stop pointing at the deleted field. */
    public void forgetField(UUID fieldId) {
        jdbc.sql("UPDATE field_proposal SET accepted_field_id = NULL WHERE accepted_field_id = :f")
                .param("f", fieldId)
                .update();
        jdbc.sql("UPDATE field_proposal SET existing_field_id = NULL WHERE existing_field_id = :f")
                .param("f", fieldId)
                .update();
    }
}
