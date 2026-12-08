package fr.cnd.auxclavierscitoyens.features.auth.service;

import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.OptionalLong;

/**
 * Mots de passe à usage unique basés sur le temps (TOTP, RFC 6238) : HMAC-SHA1, 6 chiffres,
 * période de 30 secondes. Compatible avec les applications d'authentification courantes
 * (FreeOTP, Aegis, Google Authenticator, Microsoft Authenticator...).
 */
@Service
public class TotpService {

    /** Nombre de chiffres d'un code. */
    public static final int DIGITS = 6;

    /** Durée de validité d'un code, en secondes. */
    public static final int PERIOD_SECONDS = 30;

    /** Décalage d'horloge toléré, en nombre de périodes de part et d'autre. */
    private static final int WINDOW = 1;
    private static final int SECRET_BYTES = 20;
    private static final int[] POWERS = {1, 10, 100, 1_000, 10_000, 100_000, 1_000_000};

    private final SecureRandom random = new SecureRandom();
    private final Clock clock = Clock.systemUTC();

    /**
     * Génère un nouveau secret aléatoire de 160 bits.
     *
     * @return secret encodé en Base32
     */
    public String generateSecret() {
        byte[] secret = new byte[SECRET_BYTES];
        random.nextBytes(secret);
        return Base32.encode(secret);
    }

    /**
     * Vérifie un code en refusant toute période déjà utilisée (protection contre le rejeu).
     *
     * @param base32Secret secret encodé en Base32
     * @param code         code saisi
     * @param lastUsedStep dernière période acceptée pour ce compte ({@code null} si aucune)
     * @return la période correspondant au code s'il est valide, sinon vide
     */
    public OptionalLong verify(String base32Secret, String code, Long lastUsedStep) {
        if (!isTotpFormat(code)) {
            return OptionalLong.empty();
        }
        byte[] key = Base32.decode(base32Secret);
        long current = currentStep();
        byte[] expected = code.getBytes(StandardCharsets.US_ASCII);
        for (long step = current - WINDOW; step <= current + WINDOW; step++) {
            if (lastUsedStep != null && step <= lastUsedStep) {
                continue;
            }
            byte[] candidate = generate(key, step).getBytes(StandardCharsets.US_ASCII);
            if (MessageDigest.isEqual(candidate, expected)) {
                return OptionalLong.of(step);
            }
        }
        return OptionalLong.empty();
    }

    /**
     * Calcule le code d'un secret pour une période donnée.
     *
     * @param base32Secret secret encodé en Base32
     * @param step         numéro de période (secondes Unix divisées par {@link #PERIOD_SECONDS})
     * @return code à {@link #DIGITS} chiffres
     */
    public String codeAt(String base32Secret, long step) {
        return generate(Base32.decode(base32Secret), step);
    }

    /**
     * @return numéro de la période courante
     */
    public long currentStep() {
        return clock.instant().getEpochSecond() / PERIOD_SECONDS;
    }

    /**
     * Construit l'URI {@code otpauth://} lue par les applications d'authentification.
     *
     * @param issuer       nom du service affiché
     * @param account      identifiant du compte (e-mail)
     * @param base32Secret secret encodé en Base32
     * @return URI d'enrôlement
     */
    public String otpauthUri(String issuer, String account, String base32Secret) {
        String label = encode(issuer) + ":" + encode(account);
        return "otpauth://totp/" + label
                + "?secret=" + base32Secret
                + "&issuer=" + encode(issuer)
                + "&algorithm=SHA1&digits=" + DIGITS + "&period=" + PERIOD_SECONDS;
    }

    /**
     * @param code valeur saisie
     * @return {@code true} si la valeur a la forme d'un code TOTP (6 chiffres)
     */
    public static boolean isTotpFormat(String code) {
        return code != null && code.length() == DIGITS && code.chars().allMatch(c -> c >= '0' && c <= '9');
    }

    static String generate(byte[] key, long step) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] counter = new byte[8];
            long value = step;
            for (int i = 7; i >= 0; i--) {
                counter[i] = (byte) (value & 0xFF);
                value >>= 8;
            }
            byte[] hash = mac.doFinal(counter);
            int offset = hash[hash.length - 1] & 0x0F;
            int binary = ((hash[offset] & 0x7F) << 24)
                    | ((hash[offset + 1] & 0xFF) << 16)
                    | ((hash[offset + 2] & 0xFF) << 8)
                    | (hash[offset + 3] & 0xFF);
            String code = Integer.toString(binary % POWERS[DIGITS]);
            return "0".repeat(DIGITS - code.length()) + code;
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("HmacSHA1 indisponible.", ex);
        }
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
