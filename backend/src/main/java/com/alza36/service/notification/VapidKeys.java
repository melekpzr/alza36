package com.alza36.service.notification;

import com.alza36.shared.message.LogMessage;

import java.math.BigInteger;
import java.security.AlgorithmParameters;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.ECPoint;
import java.security.spec.ECPrivateKeySpec;
import java.security.spec.ECPublicKeySpec;
import java.util.Arrays;
import java.util.Base64;

/**
 * P-256 keys in the raw form Web Push uses: the public key is a 65-byte uncompressed point
 * (0x04 || X || Y), the private key a 32-byte number; both base64url. This is the same format as the output of
 * {@code npx web-push generate-vapid-keys}. Plain Java.
 */
record VapidKeys(ECPublicKey publicKey, ECPrivateKey privateKey) {

    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64D = Base64.getUrlDecoder();
    private static final String ALGORITHM = "EC";
    private static final String CURVE = "secp256r1";
    private static final int POSITIVE = 1;
    private static final int COORDINATE_LENGTH = 32;
    private static final byte UNCOMPRESSED_PREFIX = 0x04;
    private static final int PREFIX_LENGTH = 1;
    private static final int UNCOMPRESSED_LENGTH = PREFIX_LENGTH + 2 * COORDINATE_LENGTH;
    private static final int X_START = PREFIX_LENGTH;
    private static final int Y_START = PREFIX_LENGTH + COORDINATE_LENGTH;
    static final ECParameterSpec P256 = p256();

    static VapidKeys parse(String publicKey, String privateKey) {
        try {
            ECPublicKey pub = publicKeyOf(B64D.decode(publicKey.trim()));
            KeyFactory kf = KeyFactory.getInstance(ALGORITHM);
            ECPrivateKey priv = (ECPrivateKey) kf.generatePrivate(
                    new ECPrivateKeySpec(new BigInteger(POSITIVE, B64D.decode(privateKey.trim())), P256));
            return new VapidKeys(pub, priv);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException(LogMessage.VAPID_KEYS_UNREADABLE.format(e.getMessage()), e);
        }
    }

    static VapidKeys generate() {
        KeyPair pair = newKeyPair();
        return new VapidKeys((ECPublicKey) pair.getPublic(), (ECPrivateKey) pair.getPrivate());
    }

    /** The applicationServerKey given to browsers. */
    String publicKeyBase64() {
        return B64.encodeToString(uncompressed(publicKey));
    }

    String privateKeyBase64() {
        return B64.encodeToString(fixed32(privateKey.getS()));
    }

    // ---- P-256 helpers (also used by WebPushEncryption) ----

    static KeyPair newKeyPair() {
        try {
            KeyPairGenerator gen = KeyPairGenerator.getInstance(ALGORITHM);
            gen.initialize(new ECGenParameterSpec(CURVE));
            return gen.generateKeyPair();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    static ECPublicKey publicKeyOf(byte[] uncompressed) throws GeneralSecurityException {
        if (uncompressed.length != UNCOMPRESSED_LENGTH || uncompressed[0] != UNCOMPRESSED_PREFIX) {
            throw new IllegalArgumentException(LogMessage.VAPID_PUBLIC_KEY_INVALID.format());
        }
        ECPoint point = new ECPoint(new BigInteger(POSITIVE, Arrays.copyOfRange(uncompressed, X_START, Y_START)),
                new BigInteger(POSITIVE, Arrays.copyOfRange(uncompressed, Y_START, UNCOMPRESSED_LENGTH)));
        return (ECPublicKey) KeyFactory.getInstance(ALGORITHM).generatePublic(new ECPublicKeySpec(point, P256));
    }

    static byte[] uncompressed(ECPublicKey key) {
        byte[] out = new byte[UNCOMPRESSED_LENGTH];
        out[0] = UNCOMPRESSED_PREFIX;
        System.arraycopy(fixed32(key.getW().getAffineX()), 0, out, X_START, COORDINATE_LENGTH);
        System.arraycopy(fixed32(key.getW().getAffineY()), 0, out, Y_START, COORDINATE_LENGTH);
        return out;
    }

    /** Writes the number as exactly 32 bytes (BigInteger may add a sign byte or be shorter). */
    private static byte[] fixed32(BigInteger n) {
        byte[] raw = n.toByteArray();
        byte[] out = new byte[COORDINATE_LENGTH];
        int copy = Math.min(raw.length, COORDINATE_LENGTH);
        System.arraycopy(raw, raw.length - copy, out, COORDINATE_LENGTH - copy, copy);
        return out;
    }

    private static ECParameterSpec p256() {
        try {
            AlgorithmParameters params = AlgorithmParameters.getInstance(ALGORITHM);
            params.init(new ECGenParameterSpec(CURVE));
            return params.getParameterSpec(ECParameterSpec.class);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
