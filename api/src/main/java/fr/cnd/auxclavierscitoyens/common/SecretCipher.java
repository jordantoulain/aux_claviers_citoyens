package fr.cnd.auxclavierscitoyens.common;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Chiffre les secrets applicatifs au repos (AES-256-GCM) : secrets TOTP des comptes et clés
 * API des bases de données de jeux. La clé est fournie par la variable d'environnement
 * {@code APP_ENCRYPTION_KEY} (32 octets encodés en Base64), ou à défaut par l'ancienne
 * variable {@code TOTP_ENCRYPTION_KEY}. Sans clé, l'enregistrement de secrets est refusé.
 */
@Component
public class SecretCipher {

    private static final String PREFIX = "v1:";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final SecretKeySpec key;
    private final SecureRandom random = new SecureRandom();

    /**
     * Initialise le chiffrement.
     *
     * @param base64Key clé AES-256 encodée en Base64 (vide = fonctionnalité désactivée)
     * @throws IllegalStateException si la clé fournie n'est pas une clé AES-256 valide
     */
    public SecretCipher(
            @Value("${app.security.encryption-key:${app.security.totp.encryption-key:}}") String base64Key) {
        if (base64Key == null || base64Key.isBlank()) {
            this.key = null;
            return;
        }
        byte[] raw;
        try {
            raw = Base64.getDecoder().decode(base64Key.trim());
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("APP_ENCRYPTION_KEY doit être encodée en Base64.", ex);
        }
        if (raw.length != 32) {
            throw new IllegalStateException("APP_ENCRYPTION_KEY doit contenir 32 octets (AES-256).");
        }
        this.key = new SecretKeySpec(raw, "AES");
    }

    /**
     * @return {@code true} si une clé de chiffrement est configurée
     */
    public boolean isConfigured() {
        return key != null;
    }

    /**
     * Chiffre un secret.
     *
     * @param plain secret en clair
     * @return valeur chiffrée à stocker
     */
    public String encrypt(String plain) {
        requireKey();
        try {
            byte[] iv = new byte[IV_BYTES];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            byte[] out = ByteBuffer.allocate(iv.length + encrypted.length).put(iv).put(encrypted).array();
            return PREFIX + Base64.getEncoder().encodeToString(out);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Chiffrement du secret impossible.", ex);
        }
    }

    /**
     * Déchiffre un secret.
     *
     * @param stored valeur chiffrée stockée
     * @return secret en clair
     */
    public String decrypt(String stored) {
        requireKey();
        if (stored == null || !stored.startsWith(PREFIX)) {
            throw new IllegalStateException("Format de secret chiffré inconnu.");
        }
        try {
            byte[] data = Base64.getDecoder().decode(stored.substring(PREFIX.length()));
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, data, 0, IV_BYTES));
            byte[] plain = cipher.doFinal(data, IV_BYTES, data.length - IV_BYTES);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Déchiffrement du secret impossible (clé modifiée ?).", ex);
        }
    }

    private void requireKey() {
        if (key == null) {
            throw new IllegalStateException("APP_ENCRYPTION_KEY n'est pas configurée.");
        }
    }
}
