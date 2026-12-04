package com.alza36.model.user;

import java.util.UUID;

/** A signed-in user. displayName comes from Google and may be empty for the developer sign-in. */
public record Account(UUID id, String email, String displayName) {
}
