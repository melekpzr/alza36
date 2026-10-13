package com.hatirla.tutoring.internal;

import com.hatirla.shared.error.FeatureUnavailableException;
import com.hatirla.tutoring.ChatTurn;
import com.hatirla.tutoring.Depth;

import java.util.List;

/** AI yapılandırılmamışken kullanılır; her çağrıda anlaşılır bir 503 döner. */
class UnavailableTutor implements Tutor {

    private static final String MESSAGE = "Ayrıntılı anlatım şu an kullanılamıyor. Sorunun kısa açıklamasına yukarıdan bakabilirsin.";

    @Override
    public String explain(TutoringContext context, Depth depth) {
        throw new FeatureUnavailableException(MESSAGE);
    }

    @Override
    public String reply(TutoringContext context, List<ChatTurn> history, String message) {
        throw new FeatureUnavailableException(MESSAGE);
    }
}
