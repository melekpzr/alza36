package com.alza36.service.curation.internal;

import com.alza36.model.catalog.FieldInfo;
import com.alza36.model.catalog.Topic;
import com.alza36.model.catalog.TopicInField;
import com.alza36.model.curation.TopicVerdict;
import com.alza36.model.curation.TopicVerdict.Outcome;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TopicVerdictCheckTest {

    private final TopicInField topic = new TopicInField(
            new Topic(UUID.randomUUID(), "pod-lar", "Pod'lar"),
            new FieldInfo(UUID.randomUUID(), "kubernetes", "Kubernetes", null),
            List.of("Deployment", "Service"));

    @Test
    void acceptedNameIsTrimmed() {
        TopicVerdict checked = TopicVerdictCheck.check(new TopicVerdict(Outcome.ACCEPTED, "  Helm Chart'ları ", null), topic);

        assertThat(checked).isEqualTo(new TopicVerdict(Outcome.ACCEPTED, "Helm Chart'ları", null));
    }

    @Test
    void acceptedWithoutUsableNameIsUnclear() {
        assertThat(TopicVerdictCheck.check(new TopicVerdict(Outcome.ACCEPTED, " ", null), topic).verdict())
                .isEqualTo(Outcome.UNCLEAR);
        assertThat(TopicVerdictCheck.check(new TopicVerdict(Outcome.ACCEPTED,
                "x".repeat(TopicVerdictCheck.MAX_NAME_LENGTH + 1), null), topic).verdict())
                .isEqualTo(Outcome.UNCLEAR);
    }

    @Test
    void duplicateMustNameAListedTopic() {
        assertThat(TopicVerdictCheck.check(new TopicVerdict(Outcome.DUPLICATE, null, "service"), topic))
                .isEqualTo(new TopicVerdict(Outcome.DUPLICATE, null, "Service"));
        assertThat(TopicVerdictCheck.check(new TopicVerdict(Outcome.DUPLICATE, null, "Ingress"), topic).verdict())
                .isEqualTo(Outcome.UNCLEAR);
    }

    @Test
    void missingVerdictIsUnclear() {
        assertThat(TopicVerdictCheck.check(null, topic).verdict()).isEqualTo(Outcome.UNCLEAR);
        assertThat(TopicVerdictCheck.check(new TopicVerdict(null, "Helm", null), topic).verdict())
                .isEqualTo(Outcome.UNCLEAR);
    }
}
