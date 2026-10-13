package com.hatirla.tutoring;

import java.util.List;

/** Bir soru hakkındaki takip sohbeti ve bugün kalan soru hakkı. */
public record Conversation(List<ChatTurn> turns, int remainingToday) {
}
