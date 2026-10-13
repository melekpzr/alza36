package com.hatirla.generation;

import com.hatirla.catalog.Question;
import com.hatirla.shared.ai.ModelSettings;
import org.springframework.ai.chat.client.ChatClient;

import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * İkinci AI kontrolü: soruyu doğru cevabı ve açıklamayı GÖSTERMEDEN başka bir modele çözdürür,
 * sonra {@link BlindCheck} ile karşılaştırır. Cevabı gösterip "doğru mu?" diye sormaktan daha
 * güvenilir; çünkü modeller kendilerine gösterilen cevaba katılmaya meyillidir.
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
        String options = IntStream.range(0, q.options().size())
                .mapToObj(i -> (char) ('A' + i) + ") " + q.options().get(i))
                .collect(Collectors.joining("\n"));
        return "Soru:\n" + q.prompt() + "\n\nŞıklar:\n" + options;
    }
}
