package fr.cnd.auxclavierscitoyens.features.auth.service;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.OptionalLong;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests de l'algorithme TOTP (vecteurs de la RFC 6238, annexe B, en SHA-1).
 */
class TotpServiceTest {

    private static final byte[] RFC_KEY = "12345678901234567890".getBytes(StandardCharsets.US_ASCII);

    private final TotpService totp = new TotpService();

    @Test
    void matchesRfc6238TestVectors() {
        // Codes à 8 chiffres de la RFC tronqués aux 6 derniers chiffres
        assertThat(TotpService.generate(RFC_KEY, 59L / 30)).isEqualTo("287082");
        assertThat(TotpService.generate(RFC_KEY, 1111111109L / 30)).isEqualTo("081804");
        assertThat(TotpService.generate(RFC_KEY, 1234567890L / 30)).isEqualTo("005924");
        assertThat(TotpService.generate(RFC_KEY, 2000000000L / 30)).isEqualTo("279037");
    }

    @Test
    void base32RoundTrip() {
        String encoded = Base32.encode(RFC_KEY);
        assertThat(encoded).isEqualTo("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ");
        assertThat(Base32.decode("gezd gnbv gy3t qojq gezd gnbv gy3t qojq")).isEqualTo(RFC_KEY);
    }

    @Test
    void generatedSecretHas160Bits() {
        assertThat(Base32.decode(totp.generateSecret())).hasSize(20);
    }

    @Test
    void acceptsAdjacentStepsAndRejectsReplay() {
        String secret = totp.generateSecret();
        long now = totp.currentStep();

        OptionalLong accepted = totp.verify(secret, totp.codeAt(secret, now - 1), null);
        assertThat(accepted).isPresent();

        // Même code rejoué : refusé
        assertThat(totp.verify(secret, totp.codeAt(secret, now - 1), accepted.getAsLong())).isEmpty();
        // Code hors fenêtre : refusé
        assertThat(totp.verify(secret, totp.codeAt(secret, now - 5), null)).isEmpty();
        // Format invalide : refusé
        assertThat(totp.verify(secret, "12a456", null)).isEmpty();
    }

    @Test
    void otpauthUriIsCompatibleWithAuthenticatorApps() {
        assertThat(totp.otpauthUri("Aux claviers citoyens", "admin@example.fr", "ABCDEF"))
                .isEqualTo("otpauth://totp/Aux%20claviers%20citoyens:admin%40example.fr"
                        + "?secret=ABCDEF&issuer=Aux%20claviers%20citoyens&algorithm=SHA1&digits=6&period=30");
    }
}
