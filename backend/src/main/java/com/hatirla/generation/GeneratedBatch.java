package com.hatirla.generation;

import java.util.List;

/** LLM'den beklenen JSON'un kökü: {"questions": [...]} */
public record GeneratedBatch(List<GeneratedQuestion> questions) {
}
