package com.sofzenix.esign.modules.documents;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class AesEncryptionService {

    private static final byte[] MAGIC_HEADER = "SFXENC1".getBytes(StandardCharsets.US_ASCII);
    private static final int IV_LENGTH = 12;
    private static final int TAG_BITS = 128;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final SecretKey secretKey;

    public AesEncryptionService(
            @Value("${esign.security.aes-key:sofzenix-esign-aes256-storage-master-key}") String rawKey) {
        this.secretKey = deriveAes256Key(rawKey);
    }

    public byte[] encrypt(byte[] plaintext) {
        try {
            byte[] iv = new byte[IV_LENGTH];
            RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(TAG_BITS, iv));
            byte[] ciphertext = cipher.doFinal(plaintext);

            ByteBuffer buffer = ByteBuffer.allocate(MAGIC_HEADER.length + IV_LENGTH + ciphertext.length);
            buffer.put(MAGIC_HEADER);
            buffer.put(iv);
            buffer.put(ciphertext);
            return buffer.array();
        } catch (Exception ex) {
            throw new DocumentStorageException("AES-256 encryption failed", ex);
        }
    }

    public byte[] decryptIfEncrypted(byte[] storedBytes) {
        if (storedBytes.length < MAGIC_HEADER.length + IV_LENGTH) {
            return storedBytes;
        }
        byte[] prefix = Arrays.copyOfRange(storedBytes, 0, MAGIC_HEADER.length);
        if (!Arrays.equals(prefix, MAGIC_HEADER)) {
            return storedBytes;
        }
        try {
            int ivStart = MAGIC_HEADER.length;
            byte[] iv = Arrays.copyOfRange(storedBytes, ivStart, ivStart + IV_LENGTH);
            byte[] ciphertext = Arrays.copyOfRange(storedBytes, ivStart + IV_LENGTH, storedBytes.length);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(TAG_BITS, iv));
            return cipher.doFinal(ciphertext);
        } catch (Exception ex) {
            throw new DocumentStorageException("AES-256 decryption failed", ex);
        }
    }

    private SecretKey deriveAes256Key(String rawKey) {
        try {
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            byte[] keyBytes = sha256.digest(rawKey.getBytes(StandardCharsets.UTF_8));
            return new SecretKeySpec(keyBytes, "AES");
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to derive AES-256 key", ex);
        }
    }
}
