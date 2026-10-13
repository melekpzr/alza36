package com.hatirla.tutoring.internal;

import com.hatirla.tutoring.ChatTurn;
import com.hatirla.tutoring.Depth;

import java.util.List;

/** Anlatım üreten taraf. Gerçek uygulama: {@link LlmTutor}; AI kapalıyken {@link UnavailableTutor}. */
public interface Tutor {

    String explain(TutoringContext context, Depth depth);

    String reply(TutoringContext context, List<ChatTurn> history, String message);
}
