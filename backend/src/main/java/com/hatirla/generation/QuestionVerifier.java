package com.hatirla.generation;

import com.hatirla.catalog.Question;

/** Taslak soruyu kullanıcıya gösterilmeden önce kontrol eder. */
public interface QuestionVerifier {

    Verdict verify(Question question);
}
