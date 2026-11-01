package com.example.locadora.util;

import com.example.locadora.config.AppSecurityProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

@Component
public class DataProtectionService {

    private static final String ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int IV_LENGTH = 12;
    private static final int TAG_LENGTH = 128;

    private final AppSecurityProperties securityProperties;
    private final SecureRandom random = new SecureRandom();

    public DataProtectionService(AppSecurityProperties securityProperties) {
        this.securityProperties = securityProperties;
    }

    public String protect(String plainText) {

        if (plainText == null || securityProperties.isInsecureMode()) {
            return plainText;
        }

        try {

            byte[] iv = new byte[IV_LENGTH];

            random.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);

            cipher.init(
                    Cipher.ENCRYPT_MODE,
                    buildKey(),
                    new GCMParameterSpec(TAG_LENGTH, iv));

            byte[] encrypted = cipher.doFinal(
                    plainText.getBytes(StandardCharsets.UTF_8));

            ByteBuffer buffer = ByteBuffer.allocate(iv.length + encrypted.length);

            buffer.put(iv);
            buffer.put(encrypted);

            return Base64.getEncoder()
                    .encodeToString(buffer.array());

        } catch (Exception e) {

            throw new IllegalStateException(
                    "Falha ao cifrar documento",
                    e);
        }
    }

    public String reveal(String storedValue) {

        if (storedValue == null || securityProperties.isInsecureMode()) {
            return storedValue;
        }

        try {

            byte[] allBytes = Base64.getDecoder().decode(storedValue);

            ByteBuffer buffer = ByteBuffer.wrap(allBytes);

            byte[] iv = new byte[IV_LENGTH];

            buffer.get(iv);

            byte[] encrypted = new byte[buffer.remaining()];

            buffer.get(encrypted);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);

            cipher.init(
                    Cipher.DECRYPT_MODE,
                    buildKey(),
                    new GCMParameterSpec(TAG_LENGTH, iv));

            byte[] decrypted = cipher.doFinal(encrypted);

            return new String(
                    decrypted,
                    StandardCharsets.UTF_8);

        } catch (Exception e) {

            throw new IllegalStateException(
                    "Falha ao decifrar documento",
                    e);
        }
    }

    private SecretKey buildKey() {

        byte[] keyBytes = securityProperties.getEncryptionKey()
                .getBytes(StandardCharsets.UTF_8);

        byte[] fixedKey = new byte[16];

        System.arraycopy(
                keyBytes,
                0,
                fixedKey,
                0,
                Math.min(keyBytes.length, fixedKey.length));

        return new SecretKeySpec(
                fixedKey,
                ALGORITHM);
    }
}