package fr.cnd.auxclavierscitoyens.features.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Demande de désactivation de la double authentification.
 *
 * @param motDePasse mot de passe actuel
 * @param code       code TOTP ou code de secours
 */
public record TotpDesactivationRequestDto(
        @NotBlank(message = "Le mot de passe est obligatoire.")
        @Size(max = 128, message = "Le mot de passe ne doit pas dépasser 128 caractères.")
        String motDePasse,

        @NotBlank(message = "Le code de vérification est obligatoire.")
        @Size(max = 20, message = "Le code de vérification est invalide.")
        String code
) {
}
