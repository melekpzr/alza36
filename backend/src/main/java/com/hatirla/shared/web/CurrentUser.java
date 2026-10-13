package com.hatirla.shared.web;

import java.util.UUID;

/**
 * İsteği yapan kullanıcı. Controller metotlarına parametre olarak eklenince
 * {@link CurrentUserArgumentResolver} tarafından doldurulur.
 */
public record CurrentUser(UUID id) {
}
