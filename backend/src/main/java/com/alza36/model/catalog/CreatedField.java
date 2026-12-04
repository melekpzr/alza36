package com.alza36.model.catalog;

import java.util.List;
import java.util.UUID;

public record CreatedField(FieldInfo field, List<UUID> topicIds) {}
