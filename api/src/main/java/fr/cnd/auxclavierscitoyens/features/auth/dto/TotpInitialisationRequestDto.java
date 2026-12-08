package fr.cnd.auxclavierscitoyens.features.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Demande d'initialisation de la double authentification (confirmation par mot de passe).
 *
 * @param motDePasse mot de passe actuel
 */
public record TotpInitialisationRequestDto(
        @NotBlank(message = "Le mot de passe est obligatoire.")
        @Size(max = 128, message = "Le mot de passe ne doit pas dépasser 128 caractères.")
        String motDePasse
) {
}
