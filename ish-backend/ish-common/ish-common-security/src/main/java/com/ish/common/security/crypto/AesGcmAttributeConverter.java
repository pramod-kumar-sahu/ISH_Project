package com.ish.common.security.crypto;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Enterprise JPA AttributeConverter executing transparent AES-256-GCM encryption-at-rest
 * for sensitive PII (synthetic SSNs, bank accounts).
 */
@Slf4j
@Converter
public class AesGcmAttributeConverter implements AttributeConverter<String, String> {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int TAG_LENGTH_BIT = 128;
    private static final int IV_LENGTH_BYTE = 12;

    // 256-bit AES key length requirement (32 UTF-8 characters / bytes)
    private static final int REQUIRED_KEY_BYTES = 32;
    private static final String ENV_ENCRYPTION_SECRET = "ISH_ENCRYPTION_SECRET";
    private static final String PROP_ENCRYPTION_SECRET = "ish.encryption.secret";

    private final SecretKey secretKey;
    private final SecureRandom secureRandom;

    public AesGcmAttributeConverter() {
        this(resolveConfiguredSecret());
    }

    public AesGcmAttributeConverter(String keySource) {
        if (keySource == null || keySource.trim().getBytes(StandardCharsets.UTF_8).length < REQUIRED_KEY_BYTES) {
            throw new IllegalStateException(
                    "AES-256-GCM encryption key is missing or shorter than 32 bytes. "
                            + "Set ISH_ENCRYPTION_SECRET environment variable or ish.encryption.secret system property.");
        }
        byte[] keyBytes = new byte[REQUIRED_KEY_BYTES];
        System.arraycopy(keySource.getBytes(StandardCharsets.UTF_8), 0, keyBytes, 0, REQUIRED_KEY_BYTES);
        this.secretKey = new SecretKeySpec(keyBytes, "AES");
        this.secureRandom = new SecureRandom();
    }

    private static String resolveConfiguredSecret() {
        String prop = System.getProperty(PROP_ENCRYPTION_SECRET);
        if (prop != null && !prop.isBlank()) {
            return prop;
        }
        return System.getenv(ENV_ENCRYPTION_SECRET);
    }

    @Override
    public String convertToDatabaseColumn(String attribute) {
        if (attribute == null || attribute.trim().isEmpty()) {
            return attribute;
        }
        try {
            byte[] iv = new byte[IV_LENGTH_BYTE];
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(TAG_LENGTH_BIT, iv));

            byte[] cipherText = cipher.doFinal(attribute.getBytes(StandardCharsets.UTF_8));

            ByteBuffer byteBuffer = ByteBuffer.allocate(iv.length + cipherText.length);
            byteBuffer.put(iv);
            byteBuffer.put(cipherText);

            return Base64.getEncoder().encodeToString(byteBuffer.array());
        } catch (Exception ex) {
            log.error("Error encrypting entity attribute: {}", ex.getMessage());
            throw new IllegalStateException("Failed to encrypt sensitive data", ex);
        }
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.trim().isEmpty()) {
            return dbData;
        }
        try {
            byte[] decoded = Base64.getDecoder().decode(dbData);
            ByteBuffer byteBuffer = ByteBuffer.wrap(decoded);

            byte[] iv = new byte[IV_LENGTH_BYTE];
            byteBuffer.get(iv);

            byte[] cipherText = new byte[byteBuffer.remaining()];
            byteBuffer.get(cipherText);

            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(TAG_LENGTH_BIT, iv));

            byte[] plainText = cipher.doFinal(cipherText);
            return new String(plainText, StandardCharsets.UTF_8);
        } catch (Exception ex) {
            log.error("Error decrypting entity attribute: {}", ex.getMessage());
            throw new IllegalStateException("Failed to decrypt sensitive data", ex);
        }
    }
}
