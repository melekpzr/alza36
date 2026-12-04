package com.alza36.model.catalog;

import java.util.UUID;

/** A field without its topics. */
public record FieldInfo(UUID id, String slug, String name, String description) {}
