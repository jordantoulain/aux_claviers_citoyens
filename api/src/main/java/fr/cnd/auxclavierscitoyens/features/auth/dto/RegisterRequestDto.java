package fr.cnd.auxclavierscitoyens.features.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Données d'inscription d'un nouvel administrateur.
 *
 * @param email      e-mail unique
 * @param motDePasse mot de passe (8 à 48 caractères)
 * @param nom        nom d'affichage optionnel
 */
public record RegisterRequestDto(
        @NotBlank(message = "L'adresse e-mail est obligatoire.")
        @Email(message = "L'adresse e-mail doit être valide.")
        @Size(max = 255, message = "L'adresse e-mail ne doit pas dépasser 255 caractères.")
        String email,

        @NotBlank(message = "Le mot de passe est obligatoire.")
        @Size(min = 8, max = 48, message = "Le mot de passe doit contenir entre 8 et 48 caractères.")
        String motDePasse,

        @Size(max = 120, message = "Le nom ne doit pas dépasser 120 caractères.")
        String nom
) {
}
