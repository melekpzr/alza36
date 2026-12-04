package com.alza36.model.tutoring;

import java.util.List;

/** The follow-up conversation about a question and the questions left for today. */
public record Conversation(List<ChatTurn> turns, int remainingToday) {
}
