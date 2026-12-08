package fr.cnd.auxclavierscitoyens.features.auth.service;

import fr.cnd.auxclavierscitoyens.common.BusinessRuleException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests de la politique de mot de passe (recommandations ANSSI / CNIL).
 */
class PasswordPolicyTest {

    private final PasswordPolicy policy = new PasswordPolicy();

    @Test
    void compliantPasswordsAreAccepted() {
        assertThat(policy.violations("Vigilance#2026x", "jean.dupont@example.fr", "Jean Dupont")).isEmpty();
        // Phrase de passe longue avec espaces et accents
        assertThat(policy.violations("Le Chêne et le Roseau 1668 !", "a@b.fr", null)).isEmpty();
    }

    @Test
    void tooShortPasswordIsRejected() {
        assertThat(policy.violations("Ab1!efghijk", null, null)).containsExactly("au moins 12 caractères");
    }

    @Test
    void tooLongPasswordIsRejected() {
        assertThat(policy.violations("Ab1!" + "x".repeat(130), null, null)).contains("au plus 128 caractères");
    }

    @Test
    void allCharacterClassesAreRequired() {
        String message = "au moins une majuscule, une minuscule, un chiffre et un caractère spécial";
        assertThat(policy.violations("vigilance#2026x", null, null)).containsExactly(message);
        assertThat(policy.violations("VIGILANCE#2026X", null, null)).containsExactly(message);
        assertThat(policy.violations("Vigilance#abcdx", null, null)).containsExactly(message);
        assertThat(policy.violations("Vigilance20260x", null, null)).containsExactly(message);
    }

    @Test
    void longRepetitionsAreRejected() {
        assertThat(policy.violations("Vigilance#2000000", null, null))
                .containsExactly("pas plus de 3 caractères identiques consécutifs");
    }

    @Test
    void personalInformationIsRejected() {
        assertThat(policy.violations("Jean.Dupont#2026", "jean.dupont@example.fr", null))
                .contains("ne doit pas contenir votre adresse e-mail");
        assertThat(policy.violations("Dupont#Paris2026", "x@example.fr", "Jean Dupont"))
                .contains("ne doit pas contenir votre nom");
    }

    @Test
    void commonPasswordsAreRejectedEvenWithDecorations() {
        assertThat(policy.violations("Azerty2026!!!", null, null))
                .containsExactly("ne doit pas être dérivé d'un mot de passe courant");
        assertThat(policy.violations("P@ssw0rd-2026", null, null))
                .containsExactly("ne doit pas être dérivé d'un mot de passe courant");
    }

    @Test
    void validateThrowsWithAllMessages() {
        assertThatThrownBy(() -> policy.validate("azerty", null, null))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("au moins 12 caractères")
                .hasMessageContaining("mot de passe courant");
    }
}
