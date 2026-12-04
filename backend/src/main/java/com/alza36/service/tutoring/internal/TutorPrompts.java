package com.alza36.service.tutoring.internal;

import com.alza36.model.catalog.Question;
import com.alza36.model.tutoring.Depth;
import com.alza36.model.tutoring.TutoringContext;

/** Tutor prompts. Pure text, testable and changed in one place; Turkish because the explanations are. */
final class TutorPrompts {

    private static final String ANSWERED_CORRECTLY = "doğru";
    private static final String ANSWERED_WRONGLY = "yanlış";
    private static final String REINFORCE = "Kullanıcı doğru bildi; bilgisini pekiştir.";
    private static final String EXPLAIN_MISTAKE =
            "Kullanıcının seçtiği cevabın neden cazip göründüğünü ve neden yanlış olduğunu bir iki cümleyle açıkla.";

    private static final String CONTEXT = """
            Alan: %s
            Konu: %s

            Soru: %s
            Şıklar:
            %s

            Doğru cevap: %s
            Kullanıcının cevabı: %s (%s)
            Kullanıcının zaten gördüğü kısa açıklama: %s
            """;

    private static final String SIMPLE_INSTRUCTION = """
            Bu konuyu en basit haliyle anlat:
            önce tek cümlede özü, sonra günlük hayattan bir benzetme, sonra benzetmenin konuya nasıl bağlandığı.
            %s
            Kısa açıklamayı tekrar etme, onun üzerine kur. En fazla 120 kelime.
            """;

    private static final String DEEPER_INSTRUCTION = """
            Kullanıcı basit anlatımı okudu ve daha fazlasını istiyor. Bir adım derine in:
            gerçek bir sistemde nasıl göründüğü, kısa somut bir örnek (gerekirse en fazla 10 satır kod ya da adım adım akış),
            sık yapılan bir hata ve ne zaman tercih edilmemesi gerektiği. En fazla 250 kelime.
            """;

    private static final String FOLLOW_UP_INSTRUCTION = """
            Kullanıcı bu soru hakkında takip soruları soruyor. Kısa ve net cevap ver (en fazla 150 kelime).
            Soru konuyla ilgisizse nazikçe konuya dön.
            """;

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
        return CONTEXT.formatted(c.topic().fieldName(), c.topic().topicName(), q.prompt(), q.optionsWithLetters(),
                q.correctAnswer(), c.givenAnswer(), c.answeredCorrectly() ? ANSWERED_CORRECTLY : ANSWERED_WRONGLY, q.explanation());
    }

    static String explainInstruction(Depth depth, boolean answeredCorrectly) {
        return switch (depth) {
            case SIMPLE -> SIMPLE_INSTRUCTION.formatted(answeredCorrectly
                    ? REINFORCE
                    : EXPLAIN_MISTAKE);
            case DEEPER -> DEEPER_INSTRUCTION;
        };
    }

    static String followUpInstruction() {
        return FOLLOW_UP_INSTRUCTION;
    }
}
