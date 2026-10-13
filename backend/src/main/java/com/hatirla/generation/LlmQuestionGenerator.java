package com.hatirla.generation;

import com.hatirla.catalog.QuestionCatalog.TopicInfo;
import com.hatirla.catalog.QuestionDraft;
import com.hatirla.shared.ai.ModelSettings;
import org.springframework.ai.chat.client.ChatClient;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Spring AI ile soru üretir. Çıktı {@code .entity(...)} ile doğrudan Java nesnesine
 * çevrilir; Spring AI, kayıt (record) yapısından bir JSON şeması türetip prompt'a ekler.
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
                ? "(henüz soru yok)"
                : avoidPrompts.stream().map(p -> "- " + p).collect(Collectors.joining("\n"));
        return """
                Alan: %s
                Konu: %s

                Bu konu için %d yeni soru yaz.

                Aşağıdaki sorular zaten var; bunları ya da çok benzerlerini tekrar yazma:
                %s
                """.formatted(topic.fieldName(), topic.topicName(), count, avoid);
    }
}
