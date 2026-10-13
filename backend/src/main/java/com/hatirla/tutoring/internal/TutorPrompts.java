package com.hatirla.tutoring.internal;

import com.hatirla.catalog.Question;
import com.hatirla.tutoring.Depth;

import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Öğretmen prompt'ları. Saf metin üretir; test edilebilir ve tek yerde değişir. */
final class TutorPrompts {

    private TutorPrompts() {}

    static final String SYSTEM = """
            Sen sabırlı ve sıcak bir öğretmensin. Karşındaki kişi bu alanda çalışıyor olabilir ama
            konuyu unutmuş. Amacın konuyu kalıcı olarak hatırlatmak.

            Kurallar:
            - Türkçe yaz. Teknik bir terim kullanırsan aynı cümlede ne olduğunu söyle.
            - Kısa paragraflar yaz; başlık, tablo ve madde işareti kullanma.
            - Kişiyi yargılama; yanlış cevap öğrenmenin parçası.
            - Emin olmadığın bir şeyi kesinmiş gibi söyleme.
            """;

    static String context(TutoringContext c) {
        Question q = c.question();
        String options = IntStream.range(0, q.options().size())
                .mapToObj(i -> (char) ('A' + i) + ") " + q.options().get(i))
                .collect(Collectors.joining("\n"));
        return """
                Alan: %s
                Konu: %s

                Soru: %s
                Şıklar:
                %s

                Doğru cevap: %s
                Kullanıcının cevabı: %s (%s)
                Kullanıcının zaten gördüğü kısa açıklama: %s
                """.formatted(c.topic().fieldName(), c.topic().topicName(), q.prompt(), options,
                q.correctAnswer(), c.givenAnswer(), c.answeredCorrectly() ? "doğru" : "yanlış", q.explanation());
    }

    static String explainInstruction(Depth depth, boolean answeredCorrectly) {
        return switch (depth) {
            case SIMPLE -> """
                    Bu konuyu en basit haliyle anlat:
                    önce tek cümlede özü, sonra günlük hayattan bir benzetme, sonra benzetmenin konuya nasıl bağlandığı.
                    %s
                    Kısa açıklamayı tekrar etme, onun üzerine kur. En fazla 120 kelime.
                    """.formatted(answeredCorrectly
                    ? "Kullanıcı doğru bildi; bilgisini pekiştir."
                    : "Kullanıcının seçtiği cevabın neden cazip göründüğünü ve neden yanlış olduğunu bir iki cümleyle açıkla.");
            case DEEPER -> """
                    Kullanıcı basit anlatımı okudu ve daha fazlasını istiyor. Bir adım derine in:
                    gerçek bir sistemde nasıl göründüğü, kısa somut bir örnek (gerekirse en fazla 10 satır kod ya da adım adım akış),
                    sık yapılan bir hata ve ne zaman tercih edilmemesi gerektiği. En fazla 250 kelime.
                    """;
        };
    }

    static String followUpInstruction() {
        return """
                Kullanıcı bu soru hakkında takip soruları soruyor. Kısa ve net cevap ver (en fazla 150 kelime).
                Soru konuyla ilgisizse nazikçe konuya dön.
                """;
    }
}
