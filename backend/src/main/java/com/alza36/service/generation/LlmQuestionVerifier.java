package com.alza36.service.generation;

import com.alza36.model.catalog.Question;
import com.alza36.model.generation.BlindAnswer;
import com.alza36.model.generation.Verdict;
import com.alza36.shared.ai.ModelSettings;
import org.springframework.ai.chat.client.ChatClient;

/**
 * The second AI check: another model solves the question WITHOUT seeing the correct answer or explanation, then
 * {@link BlindCheck} compares. More reliable than showing the answer and asking "is this right?", because models
 * tend to agree with the answer they are shown. The prompt text is Turkish because the content is.
 */
class LlmQuestionVerifier implements QuestionVerifier {

    static final String SYSTEM_PROMPT = """
            Sen titiz bir sınav denetçisisin. Sana bir soru ve şıkları verilecek, cevap anahtarı verilmeyecek.

            1. Soruyu kendin çöz ve doğru şıkkın metnini "answer" alanına AYNEN yaz.
            2. Şu durumlardan biri varsa "ambiguous" alanını true yap:
               - birden fazla şık savunulabilir şekilde doğru
               - hiçbir şık doğru değil
               - soru, cevabı yoruma açık bırakacak kadar belirsiz
               - soru gerçeğe aykırı bir varsayım içeriyor
            3. Gördüğün sorunları kısaca "issues" alanına yaz; sorun yoksa boş bırak.
            """;

    private static final String QUESTION_HEADING = "Soru:\n";
    private static final String OPTIONS_HEADING = "\n\nŞıklar:\n";

    private final ChatClient chat;
    private final ModelSettings settings;

    LlmQuestionVerifier(ChatClient chat, ModelSettings settings) {
        this.chat = chat;
        this.settings = settings;
    }

    @Override
    public Verdict verify(Question question) {
        BlindAnswer blind = chat.prompt()
                .options(settings.toOptions())
                .system(SYSTEM_PROMPT)
                .user(userPrompt(question))
                .call()
                .entity(BlindAnswer.class);
        return BlindCheck.judge(question.correctAnswer(), blind);
    }

    static String userPrompt(Question q) {
        return QUESTION_HEADING + q.prompt() + OPTIONS_HEADING + q.optionsWithLetters();
    }
}
