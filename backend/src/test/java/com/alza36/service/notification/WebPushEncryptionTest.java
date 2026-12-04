package com.alza36.service.notification;

import org.junit.jupiter.api.Test;

import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECPrivateKeySpec;
import java.util.Arrays;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WebPushEncryptionTest {

    private static final Base64.Decoder B64 = Base64.getUrlDecoder();

    // RFC 8291, Appendix A: "When I grow up, I want to be a watermelon"
    private static final String PLAINTEXT = "When I grow up, I want to be a watermelon";
    private static final String AS_PRIVATE = "yfWPiYE-n46HLnH0KqZOF1fJJU3MYrct3AELtAQ-oRw";
    private static final String AS_PUBLIC =
            "BP4z9KsN6nGRTbVYI_c7VJSPQTBtkgcy27mlmlMoZIIgDll6e3vCYLocInmYWAmS6TlzAC8wEqKK6PBru3jl7A8";
    private static final String UA_PRIVATE = "q1dXpw3UpT5VOmu_cf_v6ih07Aems3njxI-JWgLcM94";
    private static final String UA_PUBLIC =
            "BCVxsr7N_eNgVRqvHtD0zTZsEc6-VV-JvLexhqUzORcxaOzi6-AYWXvTBHm4bjyPjs7Vd8pZGH6SRpkNtoIAiw4";
    private static final String SALT = "DGv6ra1nlYgDCS1FRnbzlw";
    private static final String AUTH_SECRET = "BTBZMqHH6r4Tts7J_aSIgg";
    private static final String EXPECTED_BODY =
            "DGv6ra1nlYgDCS1FRnbzlwAAEABBBP4z9KsN6nGRTbVYI_c7VJSPQTBtkgcy27mlmlMoZIIgDll6e3vCYLocInmYWAmS6TlzAC8w"
            + "EqKK6PBru3jl7A_yl95bQpu6cVPTpK4Mqgkf1CXztLVBSt2Ks3oZwbuwXPXLWyouBWLVWGNWQexSgSxsj_Qulcy4a-fN";

    @Test
    void matchesRfc8291Example() throws Exception {
        KeyPair ephemeral = new KeyPair(VapidKeys.publicKeyOf(B64.decode(AS_PUBLIC)), privateKey(AS_PRIVATE));
        byte[] body = WebPushEncryption.encrypt(PLAINTEXT.getBytes(StandardCharsets.UTF_8),
                B64.decode(UA_PUBLIC), B64.decode(AUTH_SECRET), ephemeral, B64.decode(SALT));
        assertThat(body).isEqualTo(B64.decode(EXPECTED_BODY));
    }

    /** Does what the browser does: a message encrypted with a random key and salt is decrypted with the browser key. */
    @Test
    void browserCanDecryptRandomizedMessage() throws Exception {
        KeyPair browser = VapidKeys.newKeyPair();
        byte[] uaPublic = VapidKeys.uncompressed((ECPublicKey) browser.getPublic());
        byte[] auth = B64.decode(AUTH_SECRET);
        String message = "{\"title\":\"Çocuk Gelişimi\",\"body\":\"5 soru hazır\"}";

        byte[] body = WebPushEncryption.encrypt(message.getBytes(StandardCharsets.UTF_8), uaPublic, auth);

        assertThat(new String(decrypt(body, browser.getPrivate(), uaPublic, auth), StandardCharsets.UTF_8))
                .isEqualTo(message);
    }

    @Test
    void refusesContentLargerThanOneRecord() {
        KeyPair browser = VapidKeys.newKeyPair();
        byte[] uaPublic = VapidKeys.uncompressed((ECPublicKey) browser.getPublic());
        assertThatThrownBy(() -> WebPushEncryption.encrypt(new byte[4096], uaPublic, B64.decode(AUTH_SECRET)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void vapidKeysRoundTripInWebPushFormat() {
        VapidKeys keys = VapidKeys.generate();
        VapidKeys parsed = VapidKeys.parse(keys.publicKeyBase64(), keys.privateKeyBase64());
        assertThat(parsed.publicKeyBase64()).isEqualTo(keys.publicKeyBase64());
        assertThat(parsed.privateKeyBase64()).isEqualTo(keys.privateKeyBase64());
        assertThat(B64.decode(keys.publicKeyBase64())).hasSize(65);
        assertThat(B64.decode(keys.privateKeyBase64())).hasSize(32);
    }

    // ---- browser side (RFC 8291 decryption) ----

    private static byte[] decrypt(byte[] body, PrivateKey uaPrivate, byte[] uaPublic, byte[] auth) throws Exception {
        byte[] salt = Arrays.copyOfRange(body, 0, 16);
        int idLength = body[20];
        byte[] asPublic = Arrays.copyOfRange(body, 21, 21 + idLength);
        byte[] ciphertext = Arrays.copyOfRange(body, 21 + idLength, body.length);

        KeyAgreement ecdh = KeyAgreement.getInstance("ECDH");
        ecdh.init(uaPrivate);
        ecdh.doPhase(VapidKeys.publicKeyOf(asPublic), true);
        byte[] info = concat("WebPush: info\0".getBytes(StandardCharsets.US_ASCII), uaPublic, asPublic);
        byte[] ikm = hkdf(auth, ecdh.generateSecret(), info, 32);
        byte[] cek = hkdf(salt, ikm, "Content-Encoding: aes128gcm\0".getBytes(StandardCharsets.US_ASCII), 16);
        byte[] nonce = hkdf(salt, ikm, "Content-Encoding: nonce\0".getBytes(StandardCharsets.US_ASCII), 12);

        Cipher aes = Cipher.getInstance("AES/GCM/NoPadding");
        aes.init(Cipher.DECRYPT_MODE, new SecretKeySpec(cek, "AES"), new GCMParameterSpec(128, nonce));
        byte[] padded = aes.doFinal(ciphertext);
        assertThat(padded[padded.length - 1]).isEqualTo((byte) 0x02);
        return Arrays.copyOf(padded, padded.length - 1);
    }

    private static byte[] hkdf(byte[] salt, byte[] ikm, byte[] info, int length) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(salt, "HmacSHA256"));
        byte[] prk = mac.doFinal(ikm);
        mac.init(new SecretKeySpec(prk, "HmacSHA256"));
        return Arrays.copyOf(mac.doFinal(concat(info, new byte[] {1})), length);
    }

    private static byte[] concat(byte[]... parts) {
        int n = 0;
        for (byte[] p : parts) n += p.length;
        byte[] out = new byte[n];
        int at = 0;
        for (byte[] p : parts) {
            System.arraycopy(p, 0, out, at, p.length);
            at += p.length;
        }
        return out;
    }

    private static PrivateKey privateKey(String raw) throws Exception {
        return KeyFactory.getInstance("EC")
                .generatePrivate(new ECPrivateKeySpec(new BigInteger(1, B64.decode(raw)), VapidKeys.P256));
    }
}
