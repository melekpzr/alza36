package com.hatirla.generation;

import com.hatirla.catalog.AnswerText;

/**
 * "Körlemesine çözme" kuralı. Saf Java.
 *
 * <p>Üretici modelin işaretlediği cevap ile, cevabı görmeden soruyu çözen ikinci modelin
 * cevabı aynıysa ve ikinci model soruyu belirsiz bulmadıysa soru onaylanır. İki model
 * anlaşamıyorsa ya soru kötü yazılmıştır ya da cevap anahtarı yanlıştır; her iki durumda
 * da kullanıcıya göstermeyiz.
 */
public final class BlindCheck {

    private BlindCheck() {}

    public static Verdict judge(String expectedAnswer, BlindAnswer blind) {
        if (blind == null || blind.answer() == null) {
            return Verdict.rejected("doğrulayıcı cevap vermedi");
        }
        if (blind.ambiguous()) {
            return Verdict.rejected("belirsiz: " + nullToEmpty(blind.issues()));
        }
        if (!AnswerText.same(expectedAnswer, blind.answer())) {
            return Verdict.rejected("doğrulayıcı farklı cevap verdi: '" + blind.answer() + "'. "
                    + nullToEmpty(blind.issues()));
        }
        return Verdict.verified(nullToEmpty(blind.issues()));
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s.trim();
    }
}
