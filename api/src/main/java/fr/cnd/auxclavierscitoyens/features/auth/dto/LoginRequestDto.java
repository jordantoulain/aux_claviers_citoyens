package fr.cnd.auxclavierscitoyens.features.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Identifiants de connexion.
 *
 * @param email      e-mail du compte
 * @param motDePasse mot de passe (8 à 48 caractères)
 */
public record LoginRequestDto(
        @NotBlank(message = "L'adresse e-mail est obligatoire.")
        @Email(message = "L'adresse e-mail doit être valide.")
        String email,

        @NotBlank(message = "Le mot de passe est obligatoire.")
        @Size(min = 8, max = 48, message = "Le mot de passe doit contenir entre 8 et 48 caractères.")
        String motDePasse
) {
}
