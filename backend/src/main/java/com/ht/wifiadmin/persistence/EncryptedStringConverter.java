package com.ht.wifiadmin.persistence;

import com.ht.wifiadmin.inf.config.CryptoProperties;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * JPA converter that encrypts a string column at rest with AES-GCM, so the stored WiFi password is never
 * persisted in clear text. The stored value is {@code base64(iv || ciphertext+tag)}. The key comes from
 * {@link CryptoProperties} (Spring injects it because Hibernate resolves converters via the bean container).
 */
@Component
@Converter
public class EncryptedStringConverter implements AttributeConverter<String, String> {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int IV_LENGTH = 12;
    private static final int TAG_LENGTH_BITS = 128;

    private final SecretKeySpec key;
    private final SecureRandom random = new SecureRandom();

    public EncryptedStringConverter(CryptoProperties properties) {
        this.key = new SecretKeySpec(properties.secret().getBytes(StandardCharsets.UTF_8), "AES");
    }

    /**
     * {@inheritDoc}
     *
     * <p>Encrypts the attribute with AES-GCM under a fresh random IV and returns
     * {@code base64(iv || ciphertext+tag)}. {@code null} maps to {@code null}.
     *
     * @param attribute the clear-text value to encrypt (may be {@code null})
     * @return the base64-encoded IV + ciphertext, or {@code null}
     * @throws IllegalStateException if encryption fails
     */
    @Override
    public String convertToDatabaseColumn(String attribute) {
        if (attribute == null) {
            return null;
        }
        try {
            byte[] iv = new byte[IV_LENGTH];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
            byte[] cipherText = cipher.doFinal(attribute.getBytes(StandardCharsets.UTF_8));
            byte[] out = new byte[iv.length + cipherText.length];
            System.arraycopy(iv, 0, out, 0, iv.length);
            System.arraycopy(cipherText, 0, out, iv.length, cipherText.length);
            return Base64.getEncoder().encodeToString(out);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to encrypt value for persistence", e);
        }
    }

    /**
     * {@inheritDoc}
     *
     * <p>Reverses {@link #convertToDatabaseColumn}: base64-decodes, splits off the leading IV, and AES-GCM
     * decrypts (the GCM tag authenticates the ciphertext). {@code null} maps to {@code null}.
     *
     * @param dbData the stored base64 value (may be {@code null})
     * @return the decrypted clear-text, or {@code null}
     * @throws IllegalStateException if decryption or GCM tag verification fails
     */
    @Override
    public String convertToEntityAttribute(String dbData) {
        if (dbData == null) {
            return null;
        }
        try {
            byte[] in = Base64.getDecoder().decode(dbData);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH_BITS, in, 0, IV_LENGTH));
            byte[] plain = cipher.doFinal(in, IV_LENGTH, in.length - IV_LENGTH);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to decrypt persisted value", e);
        }
    }
}
