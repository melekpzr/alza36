package com.alza36.service.generation;

import com.alza36.model.catalog.QuestionDraft;
import com.alza36.model.catalog.TopicInfo;
import com.alza36.model.generation.GeneratedBatch;
import com.alza36.shared.ai.ModelSettings;
import com.alza36.shared.ai.PromptFence;
import org.springframework.ai.chat.client.ChatClient;

import java.util.List;

/**
 * Generates questions with Spring AI. The output is mapped straight to Java objects with {@code .entity(...)};
 * Spring AI derives a JSON schema from the record and adds it to the prompt. The prompt text is Turkish because
 * the generated content is.
 */
class LlmQuestionGenerator implements QuestionGenerator {

    static final String SYSTEM_PROMPT = """
            Sen deneyimli bir eğitmen ve sınav yazarısın. Görevin, bir konuyu zaten bilen ama
            unutmaya başlamış birinin bilgisini tazeleyecek kısa sorular yazmak.

            Kurallar:
            - Her şey Türkçe olsun. Yerleşik teknik terimleri (ör. "circuit breaker") olduğu gibi kullanabilirsin.
            - Sadece iki tip kullan:
              * MULTIPLE_CHOICE: tam 4 şık, yalnızca biri doğru. correctAnswer şıklardan birinin metniyle birebir aynı olmalı.
              * TRUE_FALSE: options tam olarak ["Doğru", "Yanlış"], correctAnswer bunlardan biri.
            - Ezber yerine anlamayı ölçen sorular tercih et; soruların en az yarısı kısa bir senaryo
              içersin (ör. "Ödeme servisi yanıt vermiyor, sipariş servisi ne yapmalı?").
            - Yanlış şıklar inandırıcı olsun: konuyu yarım bilen birinin seçebileceği türden.
              "Hepsi", "Hiçbiri" gibi şıklar kullanma. Doğru şık diğerlerinden belirgin uzun olmasın.
            - difficulty 1 (temel kavram) ile 5 (ileri seviye, ince ayrım) arasında olsun;
              zorlukları dengeli dağıt.
            - explanation: doğru cevabın NEDEN doğru olduğunu en basit dille, mümkünse günlük
              hayattan bir benzetmeyle anlat. 2-4 cümle.
            - Tartışmalı, sürüme veya ürüne göre değişen ya da cevabı yoruma açık sorular yazma.
            - Alan ve konu adı bir eğitim konusu değilse ya da zarar vermeye, yasa dışı faaliyetlere, şiddete veya
              cinselliğe yönelikse soru yazma; questions listesini boş döndür.
            """ + PromptFence.DATA_RULE;

    private static final String NO_QUESTIONS_YET = "(henüz soru yok)";

    private static final String USER_TEMPLATE = """
            Alan: %s
            Konu: %s

            Bu konu için %d yeni soru yaz.

            Aşağıdaki sorular zaten var; bunları ya da çok benzerlerini tekrar yazma:
            %s
            """;

    private final ChatClient chat;
    private final ModelSettings settings;

    LlmQuestionGenerator(ChatClient chat, ModelSettings settings) {
        this.chat = chat;
        this.settings = settings;
    }

    @Override
    public List<QuestionDraft> generate(TopicInfo topic, int count, List<String> avoidPrompts) {
        GeneratedBatch batch = chat.prompt()
                .options(settings.toOptions())
                .system(SYSTEM_PROMPT)
                .user(userPrompt(topic, count, avoidPrompts))
                .call()
                .entity(GeneratedBatch.class);
        return batch == null || batch.questions() == null ? List.of() : batch.questions();
    }

    static String userPrompt(TopicInfo topic, int count, List<String> avoidPrompts) {
        String avoid = avoidPrompts.isEmpty()
                ? NO_QUESTIONS_YET
                : PromptFence.wrapList(PromptFence.TAG_DATA, avoidPrompts);
        // Field and topic names come from user requests (checked by an LLM), so they are fenced as data.
        return USER_TEMPLATE.formatted(PromptFence.wrap(PromptFence.TAG_DATA, topic.fieldName()),
                PromptFence.wrap(PromptFence.TAG_DATA, topic.topicName()), count, avoid);
    }
}
