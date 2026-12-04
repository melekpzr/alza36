package com.alza36.shared.web;

import java.util.UUID;

/**
 * The user making the request. Declaring it as a controller method parameter makes
 * {@link CurrentUserArgumentResolver} fill it in, and makes the endpoint require a session.
 */
public record CurrentUser(UUID id) {
}
