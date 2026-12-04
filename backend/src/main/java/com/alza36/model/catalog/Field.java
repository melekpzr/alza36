package com.alza36.model.catalog;

import java.util.List;
import java.util.UUID;

public record Field(UUID id, String slug, String name, String description, List<Topic> topics) {}
