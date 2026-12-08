package fr.cnd.auxclavierscitoyens.features.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Code de vérification : code TOTP à 6 chiffres ou code de secours.
 *
 * @param code code saisi
 */
public record TotpCodeRequestDto(
        @NotBlank(message = "Le code de vérification est obligatoire.")
        @Size(max = 20, message = "Le code de vérification est invalide.")
        String code
) {
}
