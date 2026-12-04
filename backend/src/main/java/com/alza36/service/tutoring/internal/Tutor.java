package com.alza36.service.tutoring.internal;

import com.alza36.model.tutoring.ChatTurn;
import com.alza36.model.tutoring.Depth;
import com.alza36.model.tutoring.TutoringContext;

import java.util.List;

/** Produces explanations. Real implementation: {@link LlmTutor}; with AI off, {@link UnavailableTutor}. */
public interface Tutor {

    String explain(TutoringContext context, Depth depth);

    String reply(TutoringContext context, List<ChatTurn> history, String message);
}
