package com.alza36.model.catalog;

import java.util.UUID;

/** Context given to the LLM when generating and explaining: "Microservice Architecture / Saga Pattern". */
public record TopicInfo(UUID topicId, String fieldName, String topicName) {}
