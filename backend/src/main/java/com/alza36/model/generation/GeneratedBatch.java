package com.alza36.model.generation;

import com.alza36.model.catalog.QuestionDraft;

import java.util.List;

/** Root of the JSON expected from the LLM: {"questions": [...]} */
public record GeneratedBatch(List<QuestionDraft> questions) {
}
