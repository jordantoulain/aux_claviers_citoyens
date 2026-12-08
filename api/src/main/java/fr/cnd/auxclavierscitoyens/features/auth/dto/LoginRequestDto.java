package fr.cnd.auxclavierscitoyens.features.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Identifiants de connexion.
 *
 * @param email      e-mail du compte
 * @param motDePasse mot de passe
 */
public record LoginRequestDto(
        @NotBlank(message = "L'adresse e-mail est obligatoire.")
        @Email(message = "L'adresse e-mail doit être valide.")
        String email,

        @NotBlank(message = "Le mot de passe est obligatoire.")
        @Size(max = 128, message = "Le mot de passe ne doit pas dépasser 128 caractères.")
        String motDePasse
) {
}
