package com.vanam.pencildrive.service;
import com.vanam.pencildrive.Config.CryptoProperties;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.security.SecureRandom;


@Service
public class EncryptDecryptPublicLink {


    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int IV_LENGTH_BYTES = 12;
    private static final int TAG_LENGTH_BITS = 128;

    private final String activeKeyVersion;
    private final Map<String, SecretKeySpec> keyRing = new HashMap<>();
    private final SecureRandom secureRandom = new SecureRandom();

    public EncryptDecryptPublicLink(CryptoProperties props) {
        this.activeKeyVersion = props.getActiveKeyVersion();

        if(props.getKeys() == null || props.getKeys().isEmpty()) {
            throw new IllegalStateException("No encryption keys configured under app.crypto.keys");
        }

        props.getKeys().forEach((version, base64Key) -> {
            byte[] keyBytes = Base64.getDecoder().decode(base64Key);

            if(keyBytes.length != 32) {
                throw new IllegalStateException("AES-256 key for version" + version + "'must be 32 bytes'");
            }
            keyRing.put(version, new SecretKeySpec(keyBytes, "AES"));
        });

        if(!keyRing.containsKey(activeKeyVersion)) {
            throw new IllegalStateException("'Active Key Version'" + activeKeyVersion + "'not found in keyRing'");
        }
    }




    protected String encrypt(String  pulicId) {

        try {
            byte[] iv = new byte[IV_LENGTH_BYTES];
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(ALGORITHM);
            SecretKeySpec key = keyRing.get(activeKeyVersion);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH_BITS, iv));

            byte[] cipherText = cipher.doFinal(pulicId.getBytes(StandardCharsets.UTF_8));

            ByteBuffer buffer = ByteBuffer.allocate(iv.length + cipherText.length);
            buffer.put(iv);
            buffer.put(cipherText);

            String encoded = Base64.getUrlEncoder().withoutPadding().encodeToString(buffer.array());
            return "http://localhost:8080/api/drive/data/file/shared-link/" + activeKeyVersion + "." + encoded;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to encrypt token", e);
        }
    }


    protected String decrypt(String token) {
        if(token == null || !token.contains(".")) {
            throw new IllegalStateException("Invalid token format");
        }

        String[] parts = token.split("\\.", 2);
        String version = parts[0];
        String encodedPayload = parts[1];

        SecretKeySpec key = keyRing.get(version);
        if(key == null) {
            throw new IllegalStateException("Unknown token Key version");
        }

        try {
            byte[] decoded = Base64.getUrlDecoder().decode(encodedPayload);
            if(decoded.length <= IV_LENGTH_BYTES) {
                throw new IllegalStateException(("Invalid token payload"));
            }

            ByteBuffer buffer = ByteBuffer.wrap(decoded);
            byte[] iv = new byte[IV_LENGTH_BYTES];
            buffer.get(iv);

            byte[] cipherText = new byte[buffer.remaining()];
            buffer.get(cipherText);

            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH_BITS, iv));

            byte[] plainBytes = cipher.doFinal(cipherText);
            return new String(plainBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("Invalid or tampered token", e);
        }
    }


    // Convenience wrappers for PencilDrive UUIDs
    public String encryptUuid(UUID uuid) {
        return encrypt(uuid.toString());
    }

    public UUID decryptUuid(String token) {
        return UUID.fromString(decrypt(token));
    }

}
