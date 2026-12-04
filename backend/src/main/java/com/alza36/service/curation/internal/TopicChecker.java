package com.alza36.service.curation.internal;

import com.alza36.model.catalog.TopicInField;
import com.alza36.model.curation.TopicVerdict;

/** Judges whether a requested subject can replace a topic of a field. Real implementation: {@link LlmTopicChecker}. */
public interface TopicChecker {

    TopicVerdict check(TopicInField topic, String request);
}
