package com.alza36.service.generation;

import com.alza36.model.catalog.Question;
import com.alza36.model.generation.Verdict;

/** Checks a draft question before it is shown to users. */
public interface QuestionVerifier {

    Verdict verify(Question question);
}
