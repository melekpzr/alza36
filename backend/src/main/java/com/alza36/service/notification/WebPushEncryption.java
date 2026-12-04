package com.alza36.service.notification;

import com.alza36.shared.message.LogMessage;

import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.SecureRandom;
import java.security.interfaces.ECPublicKey;
import java.util.Arrays;

/**
 * Encrypts the notification with the browser's key (RFC 8291, "aes128gcm" content encoding).
 * The push service (Google, Apple, Mozilla) cannot read the content; only that browser can decrypt it. Plain Java.
 *
 * <p>Every message uses a new ephemeral key pair and a random salt. The test uses the fixed values of RFC 8291
 * Appendix A through {@link #encrypt(byte[], byte[], byte[], KeyPair, byte[])}.
 */
final class WebPushEncryption {

    /** A single record: the content must fit below this (push services accept about 4 KB). */
    private static final int RECORD_SIZE = 4096;
    private static final int SALT_LENGTH = 16;
    private static final int RECORD_SIZE_LENGTH = 4;
    private static final int KEY_LENGTH_LENGTH = 1;
    private static final int TAG_LENGTH = 16;
    private static final int TAG_LENGTH_BITS = 128;
    private static final int PADDING_DELIMITER_LENGTH = 1;
    /** RFC 8188: the delimiter of the last record. */
    private static final byte LAST_RECORD_DELIMITER = 0x02;
    private static final int IKM_LENGTH = 32;
    private static final int CONTENT_KEY_LENGTH = 16;
    private static final int NONCE_LENGTH = 12;
    private static final byte HKDF_FIRST_BLOCK = 1;
    private static final byte[] KEY_INFO = "WebPush: info\0".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] CONTENT_KEY_INFO = "Content-Encoding: aes128gcm\0".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] NONCE_INFO = "Content-Encoding: nonce\0".getBytes(StandardCharsets.US_ASCII);
    private static final String KEY_AGREEMENT = "ECDH";
    private static final String CIPHER = "AES/GCM/NoPadding";
    private static final String CIPHER_KEY = "AES";
    private static final String HMAC = "HmacSHA256";
    private static final SecureRandom RANDOM = new SecureRandom();

    private WebPushEncryption() {}

    /**
     * @param uaPublic the browser's public key (the subscription's p256dh, 65 bytes)
     * @param authSecret the subscription's auth value (16 bytes)
     * @return the body to send to the push service
     */
    static byte[] encrypt(byte[] plaintext, byte[] uaPublic, byte[] authSecret) {
        byte[] salt = new byte[SALT_LENGTH];
        RANDOM.nextBytes(salt);
        return encrypt(plaintext, uaPublic, authSecret, VapidKeys.newKeyPair(), salt);
    }

    static byte[] encrypt(byte[] plaintext, byte[] uaPublic, byte[] authSecret, KeyPair ephemeral, byte[] salt) {
        if (plaintext.length + PADDING_DELIMITER_LENGTH + TAG_LENGTH > RECORD_SIZE) {
            throw new IllegalArgumentException(LogMessage.PUSH_PAYLOAD_TOO_LARGE.format(plaintext.length));
        }
        try {
            byte[] asPublic = VapidKeys.uncompressed((ECPublicKey) ephemeral.getPublic());

            KeyAgreement ecdh = KeyAgreement.getInstance(KEY_AGREEMENT);
            ecdh.init(ephemeral.getPrivate());
            ecdh.doPhase(VapidKeys.publicKeyOf(uaPublic), true);
            byte[] ecdhSecret = ecdh.generateSecret();

            // IKM = HKDF(auth_secret, ecdh_secret, "WebPush: info" || 0x00 || ua_public || as_public, 32)
            byte[] keyInfo = concat(KEY_INFO, uaPublic, asPublic);
            byte[] ikm = hkdf(authSecret, ecdhSecret, keyInfo, IKM_LENGTH);
            byte[] cek = hkdf(salt, ikm, CONTENT_KEY_INFO, CONTENT_KEY_LENGTH);
            byte[] nonce = hkdf(salt, ikm, NONCE_INFO, NONCE_LENGTH);

            // A single, final record: content || 0x02
            byte[] padded = Arrays.copyOf(plaintext, plaintext.length + PADDING_DELIMITER_LENGTH);
            padded[plaintext.length] = LAST_RECORD_DELIMITER;
            Cipher aes = Cipher.getInstance(CIPHER);
            aes.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(cek, CIPHER_KEY), new GCMParameterSpec(TAG_LENGTH_BITS, nonce));
            byte[] ciphertext = aes.doFinal(padded);

            // Header: salt (16) || record size (4) || key length (1) || ephemeral public key (65)
            ByteBuffer header = ByteBuffer.allocate(SALT_LENGTH + RECORD_SIZE_LENGTH + KEY_LENGTH_LENGTH + asPublic.length);
            header.put(salt).putInt(RECORD_SIZE).put((byte) asPublic.length).put(asPublic);
            return concat(header.array(), ciphertext);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(LogMessage.PUSH_ENCRYPTION_FAILED.format(), e);
        }
    }

    /** HKDF-SHA-256 (RFC 5869) with at most 32 bytes of output: a single Expand step is enough. */
    private static byte[] hkdf(byte[] salt, byte[] ikm, byte[] info, int length) throws GeneralSecurityException {
        byte[] prk = hmac(salt, ikm);
        return Arrays.copyOf(hmac(prk, concat(info, new byte[] {HKDF_FIRST_BLOCK})), length);
    }

    private static byte[] hmac(byte[] key, byte[] data) throws GeneralSecurityException {
        Mac mac = Mac.getInstance(HMAC);
        mac.init(new SecretKeySpec(key, HMAC));
        return mac.doFinal(data);
    }

    private static byte[] concat(byte[]... parts) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (byte[] p : parts) {
            out.writeBytes(p);
        }
        return out.toByteArray();
    }
}
