package com.atm.security;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public final class PinCrypto {
    private static final int ITERATIONS = 120_000;
    private static final int KEY_LENGTH = 256;

    private PinCrypto() {}

    public static String generateSalt() {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    public static String hash(String pin, String encodedSalt) {
        if (pin == null || !pin.matches("\\d{4,6}"))
            throw new IllegalArgumentException("PIN must contain 4 to 6 digits");
        try {
            byte[] salt = Base64.getDecoder().decode(encodedSalt);
            PBEKeySpec spec = new PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_LENGTH);
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return Base64.getEncoder().encodeToString(factory.generateSecret(spec).getEncoded());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Unable to hash PIN", e);
        }
    }

    public static boolean verify(String pin, String hash, String salt) {
        if (pin == null || hash == null || salt == null) return false;
        return MessageDigest.isEqual(hash(pin, salt).getBytes(java.nio.charset.StandardCharsets.UTF_8),
                hash.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
}
