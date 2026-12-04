package com.alza36.service.curation.internal;

import com.alza36.model.catalog.TopicInField;
import com.alza36.model.curation.TopicVerdict;
import com.alza36.shared.error.FeatureUnavailableException;
import com.alza36.shared.message.ErrorMessage;

/** Used while AI is not configured: without the check a topic cannot be replaced. */
class UnavailableTopicChecker implements TopicChecker {

    @Override
    public TopicVerdict check(TopicInField topic, String request) {
        throw new FeatureUnavailableException(ErrorMessage.TOPIC_CHECK_UNAVAILABLE);
    }
}
