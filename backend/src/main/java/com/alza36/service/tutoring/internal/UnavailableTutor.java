package com.alza36.service.tutoring.internal;

import com.alza36.model.tutoring.ChatTurn;
import com.alza36.model.tutoring.Depth;
import com.alza36.model.tutoring.TutoringContext;
import com.alza36.shared.error.FeatureUnavailableException;
import com.alza36.shared.message.ErrorMessage;

import java.util.List;

/** Used while AI is not configured; every call returns a clear 503. */
class UnavailableTutor implements Tutor {

    @Override
    public String explain(TutoringContext context, Depth depth) {
        throw new FeatureUnavailableException(ErrorMessage.TUTOR_UNAVAILABLE);
    }

    @Override
    public String reply(TutoringContext context, List<ChatTurn> history, String message) {
        throw new FeatureUnavailableException(ErrorMessage.TUTOR_UNAVAILABLE);
    }
}
