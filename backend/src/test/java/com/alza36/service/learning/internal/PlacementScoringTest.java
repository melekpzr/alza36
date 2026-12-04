package com.alza36.service.learning.internal;

import com.alza36.service.learning.internal.PlacementScorer.Evidence;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PlacementScoringTest {

    private static int level(Evidence... evidence) {
        return PlacementScorer.level(List.of(evidence));
    }

    @Test
    void bothRightPutsYouHigh() {
        assertThat(level(new Evidence(2, true), new Evidence(4, true))).isEqualTo(4);
    }

    @Test
    void easyRightHardWrongPutsYouInTheMiddle() {
        assertThat(level(new Evidence(2, true), new Evidence(4, false))).isEqualTo(3);
    }

    @Test
    void bothWrongPutsYouAtTheStart() {
        assertThat(level(new Evidence(2, false), new Evidence(4, false))).isEqualTo(1);
    }

    @Test
    void contradictoryAnswersLeanTowardTheMiddle() {
        // Missing the easy one but getting the hard one: most likely carelessness or luck
        assertThat(level(new Evidence(2, false), new Evidence(4, true))).isEqualTo(4);
    }

    @Test
    void singleMediumProbe() {
        assertThat(level(new Evidence(3, true))).isEqualTo(3);
        assertThat(level(new Evidence(3, false))).isEqualTo(2);
    }

    @Test
    void noEvidenceGivesTheDefault() {
        assertThat(PlacementScorer.level(List.of())).isEqualTo(PlacementScorer.DEFAULT_LEVEL);
    }

    @Test
    void planUsesTwoProbesWhenTheyFit() {
        assertThat(PlacementPlan.difficultiesPerTopic(5)).containsExactly(2, 4);
        assertThat(PlacementPlan.topicsThatFit(5)).isEqualTo(5);
    }

    @Test
    void planFallsBackToOneProbeAndCapsTheTest() {
        assertThat(PlacementPlan.difficultiesPerTopic(6)).containsExactly(3);
        assertThat(PlacementPlan.topicsThatFit(12)).isEqualTo(PlacementPlan.MAX_QUESTIONS);
    }
}
