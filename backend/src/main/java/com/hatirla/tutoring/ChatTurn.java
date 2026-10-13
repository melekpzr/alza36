package com.hatirla.tutoring;

/** Takip sohbetindeki bir mesaj. */
public record ChatTurn(Role role, String text) {

    public enum Role { USER, TUTOR }
}
