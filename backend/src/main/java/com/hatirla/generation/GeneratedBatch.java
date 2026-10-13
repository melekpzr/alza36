package com.hatirla.generation;

import com.hatirla.catalog.QuestionDraft;

import java.util.List;

/** LLM'den beklenen JSON'un kökü: {"questions": [...]} */
record GeneratedBatch(List<QuestionDraft> questions) {
}
