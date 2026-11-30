package com.voltgrid.station.application;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Seals OCPP wire payloads so a committed command can be recovered without storing a raw RFID token.
 * Ciphertext is unreadable without the dispatch key. The fingerprint is an HMAC, not a naked hash.
 */
@Component
public class CommandDispatchSealer {

    public static final String LOCAL_DEVELOPMENT_KEY = "0123456789abcdef0123456789abcdef";
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_BITS = 128;
    private static final String PREFIX = "v1:";

    private final byte[] key;
    private final SecureRandom random = new SecureRandom();

    public CommandDispatchSealer(
            @Value("${voltgrid.station.command-dispatch-key:" + LOCAL_DEVELOPMENT_KEY + "}") String keyMaterial
    ) {
        String material = keyMaterial == null || keyMaterial.isBlank() ? LOCAL_DEVELOPMENT_KEY : keyMaterial;
        try {
            this.key = MessageDigest.getInstance("SHA-256").digest(material.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Command dispatch key cannot be initialized", exception);
        }
    }

    public String seal(String plaintext) {
        if (plaintext == null) {
            throw new IllegalArgumentException("Command payload must not be null");
        }
        byte[] iv = new byte[GCM_IV_LENGTH];
        random.nextBytes(iv);
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            byte[] packed = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, packed, 0, iv.length);
            System.arraycopy(encrypted, 0, packed, iv.length, encrypted.length);
            return PREFIX + Base64.getEncoder().encodeToString(packed);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Command payload could not be sealed", exception);
        }
    }

    public String open(String sealed) {
        if (sealed == null || !sealed.startsWith(PREFIX)) {
            throw new IllegalStateException("Command dispatch seal is invalid");
        }
        try {
            byte[] packed = Base64.getDecoder().decode(sealed.substring(PREFIX.length()));
            if (packed.length <= GCM_IV_LENGTH) {
                throw new IllegalStateException("Command dispatch seal is invalid");
            }
            byte[] iv = new byte[GCM_IV_LENGTH];
            byte[] encrypted = new byte[packed.length - GCM_IV_LENGTH];
            System.arraycopy(packed, 0, iv, 0, GCM_IV_LENGTH);
            System.arraycopy(packed, GCM_IV_LENGTH, encrypted, 0, encrypted.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(GCM_TAG_BITS, iv));
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException exception) {
            throw new IllegalStateException("Command dispatch seal is invalid", exception);
        }
    }

    public String fingerprint(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Token fingerprint input must not be null");
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Token fingerprint could not be calculated", exception);
        }
    }

    public boolean sameFingerprint(String left, String right) {
        if (left == null || right == null) {
            return false;
        }
        return MessageDigest.isEqual(left.getBytes(StandardCharsets.UTF_8), right.getBytes(StandardCharsets.UTF_8));
    }
}
