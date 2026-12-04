package com.alza36.model.tutoring;

/** One message in the follow-up conversation. */
public record ChatTurn(Role role, String text) {

    public enum Role { USER, TUTOR }
}
