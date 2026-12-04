package com.alza36.service.curation.internal;

import com.alza36.model.curation.FieldDesign;
import com.alza36.model.curation.FieldProposal.Status;
import com.alza36.shared.message.ErrorMessage;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FieldDesignCheckTest {

    private static FieldDesign newField(String name, List<String> topics) {
        return new FieldDesign(Status.NEW, name, "Konteyner orkestrasyonu.", topics, null, null);
    }

    @Test
    void acceptsAWellFormedNewField() {
        var d = FieldDesignCheck.check(newField("  Kubernetes ", List.of("Pod", "Deployment", "Service", "Ingress", "ConfigMap")));
        assertThat(d.verdict()).isEqualTo(Status.NEW);
        assertThat(d.name()).isEqualTo("Kubernetes");
        assertThat(d.topics()).hasSize(5);
    }

    @Test
    void dropsBlankAndDuplicateTopicsKeepingTheFirst() {
        var d = FieldDesignCheck.check(newField("Kubernetes",
                List.of("Pod", " pod ", "", "Deployment", "Service", "Ingress", "Pod.")));
        assertThat(d.topics()).containsExactly("Pod", "Deployment", "Service", "Ingress");
    }

    @Test
    void rejectsWhenTooFewTopicsRemain() {
        var d = FieldDesignCheck.check(newField("Kubernetes", List.of("Pod", "pod", "Service")));
        assertThat(d.verdict()).isEqualTo(Status.REJECTED);
        assertThat(d.reason()).contains("yeterli sayıda konu");
    }

    @Test
    void capsTheTopicCount() {
        List<String> many = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            many.add("Konu " + i);
        }
        assertThat(FieldDesignCheck.check(newField("Kubernetes", many)).topics()).hasSize(FieldDesignCheck.MAX_TOPICS);
    }

    @Test
    void rejectsNamesThatCannotBeAField() {
        assertThat(FieldDesignCheck.check(newField("?", List.of("a", "b", "c", "d"))).verdict()).isEqualTo(Status.REJECTED);
        assertThat(FieldDesignCheck.check(newField("x".repeat(61), List.of("a", "b", "c", "d"))).verdict())
                .isEqualTo(Status.REJECTED);
    }

    @Test
    void keepsTheModelsRejectionReasonOrFallsBackToAPoliteOne() {
        assertThat(FieldDesignCheck.check(FieldDesign.rejected("Çok geniş; örneğin 'Organik kimya' yaz.")).reason())
                .isEqualTo("Çok geniş; örneğin 'Organik kimya' yaz.");
        assertThat(FieldDesignCheck.check(FieldDesign.rejected(" ")).reason()).isEqualTo(ErrorMessage.FIELD_REQUEST_UNCLEAR.format());
    }

    @Test
    void existingWithoutANameIsRejected() {
        var d = FieldDesignCheck.check(new FieldDesign(Status.EXISTING, null, null, null, " ", null));
        assertThat(d.verdict()).isEqualTo(Status.REJECTED);
    }

    @Test
    void missingOrBrokenOutputIsRejected() {
        assertThat(FieldDesignCheck.check(null).verdict()).isEqualTo(Status.REJECTED);
    }
}
