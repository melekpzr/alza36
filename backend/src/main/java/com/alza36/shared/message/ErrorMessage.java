package com.alza36.shared.message;

import org.slf4j.helpers.MessageFormatter;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Every error and warning text shown to the user. Texts are Turkish because the product is; {@code {}} marks an
 * argument. The constant name travels to the client as {@code code} in ProblemDetail (with the arguments as
 * {@code args}), so the frontend can show its own translation instead of {@code detail}.
 */
public enum ErrorMessage {

    // ---- Not found ----
    QUESTION_NOT_FOUND("Soru bulunamadı: {}"),
    TOPIC_NOT_FOUND("Konu bulunamadı: {}"),
    FIELD_NOT_FOUND("Alan bulunamadı: {}"),
    SELECTED_FIELD_NOT_FOUND("Seçili alan bulunamadı: {}"),
    USER_NOT_FOUND("Kullanıcı bulunamadı: {}"),
    SIGN_IN_METHOD_NOT_FOUND("Giriş yöntemi bulunamadı: {}"),
    PENDING_PROPOSAL_NOT_FOUND("Bekleyen öneri bulunamadı: {}"),

    // ---- Authentication ----
    SESSION_REQUIRED("Giriş yapılmamış ya da oturumun süresi dolmuş."),
    GOOGLE_SIGN_IN_FAILED("Google girişi doğrulanamadı. Tekrar dene."),
    GOOGLE_EMAIL_NOT_VERIFIED("Google hesabının e-postası doğrulanmamış."),
    ACCOUNT_EMAIL_MISSING("Hesabın e-posta adresi alınamadı."),

    // ---- Conflicts ----
    PROPOSAL_REJECTED("Reddedilen bir öneri eklenemez."),
    NO_TOPIC_SELECTED("En az bir konu seç."),
    PUSH_SERVICE_UNSUPPORTED("Bu tarayıcının bildirim servisi desteklenmiyor."),
    EMAIL_LINKED_TO_ANOTHER_GOOGLE_ACCOUNT("Bu e-posta başka bir Google hesabına bağlı."),
    ANSWER_BEFORE_EXPLANATION("Anlatım için önce soruyu cevapla."),
    LAST_TOPIC("Alanın son konusu silinemez. Alanı tümüyle silebilirsin."),
    TOPIC_NAME_TAKEN("Bu alanda aynı adda bir konu zaten var."),
    TOPIC_UNRELATED("“{}” {} alanıyla ilgili görünmüyor. Bu alana uyan bir konu yazmayı dener misin?"),
    TOPIC_DUPLICATE("Bu konu zaten alanın “{}” konusunun kapsamında. Başka bir konu yazmayı dener misin?"),
    TOPIC_UNCLEAR("Bundan bir öğrenme konusu çıkaramadık. Konuyu biraz daha açık yazar mısın?"),

    // ---- Unavailable features ----
    FIELD_DESIGN_UNAVAILABLE("Yeni alan eklemek şu an mümkün değil. Mevcut alanlardan seçebilirsin."),
    GOOGLE_SIGN_IN_DISABLED("Google ile giriş yapılandırılmamış."),
    PUSH_DISABLED("Bildirimler sunucuda henüz açılmadı."),
    TOPIC_CHECK_UNAVAILABLE("Konu değiştirmek şu an mümkün değil. Biraz sonra tekrar dene."),
    TUTOR_UNAVAILABLE("Ayrıntılı anlatım şu an kullanılamıyor. Sorunun kısa açıklamasına yukarıdan bakabilirsin."),

    // ---- Daily limits ----
    FOLLOW_UP_LIMIT_REACHED("Bugünkü takip sorusu hakkın doldu. Yarın yeniden sorabilirsin."),
    FIELD_LIMIT_REACHED(
            "En fazla {} alanın olabilir. Kullanmadığın bir alanı silerek yer açabilirsin."),
    TOPIC_CHANGE_LIMIT_REACHED("Bugünkü konu değiştirme hakkın doldu. Yarın yeniden deneyebilirsin."),
    FIELD_REQUEST_LIMIT_REACHED(
            "Bugünkü yeni alan isteği hakkın doldu. Yarın yeniden deneyebilir ya da mevcut alanlardan seçebilirsin."),

    // ---- AI credits ----
    CREDITS_EXHAUSTED("Bu ayki yapay zekâ kredin bitti. Kredin ay başında yenilenecek."),

    // ---- Unsupported ----
    QUESTION_TYPE_NOT_GRADABLE("{} tipindeki sorular henüz puanlanamıyor."),

    // ---- Field request warnings (shown as the proposal's reason) ----
    FIELD_REQUEST_UNCLEAR(
            "Bu istekten bir öğrenme alanı çıkaramadık. Alanın adını biraz daha açık yazmayı dener misin?"),
    FIELD_TOO_NARROW(
            "Bu alan için yeterli sayıda konu çıkaramadık. Biraz daha geniş bir alan yazmayı dener misin?"),
    EXISTING_FIELD_NOT_MATCHED(
            "Benzer bir alan bulduk ama eşleştiremedik. Alanın adını farklı yazmayı dener misin?"),

    // ---- Request validation (the frontend does not prevent these) ----
    /** Arguments come from the violated constraint's attributes, in this order. */
    FIELD_REQUEST_LENGTH("Alan adı {} ile {} karakter arasında olmalı.", "min", "max"),
    TOO_MANY_TOPICS("En fazla {} konu seçebilirsin.", "max"),
    NOTIFY_TIME_REQUIRED("Bildirim saatini seç."),
    INVALID_REQUEST("Gönderilen bilgiler geçerli değil. Kontrol edip tekrar dene."),
    INVALID_LINK("Bu bağlantı geçersiz.");

    /**
     * Names usable as a validation constraint's {@code message} (annotations need compile-time constants, which
     * enum names are not). {@code ErrorMessageTest} checks each one matches a constant above.
     */
    public static final class Codes {
        public static final String FIELD_REQUEST_LENGTH = "FIELD_REQUEST_LENGTH";
        public static final String TOO_MANY_TOPICS = "TOO_MANY_TOPICS";
        public static final String NOTIFY_TIME_REQUIRED = "NOTIFY_TIME_REQUIRED";

        private Codes() {}
    }

    private final String template;
    private final List<String> constraintAttributes;

    ErrorMessage(String template, String... constraintAttributes) {
        this.template = template;
        this.constraintAttributes = List.of(constraintAttributes);
    }

    /** The message with this name, if any; used to resolve a validation constraint's {@code message}. */
    public static Optional<ErrorMessage> named(String name) {
        return Arrays.stream(values()).filter(m -> m.name().equals(name)).findFirst();
    }

    /** For validation messages: the constraint attributes (e.g. "min", "max") that fill the placeholders. */
    public List<String> constraintAttributes() {
        return constraintAttributes;
    }

    /** The text with each {@code {}} replaced by the next argument. */
    public String format(Object... args) {
        return MessageFormatter.arrayFormat(template, args).getMessage();
    }
}
