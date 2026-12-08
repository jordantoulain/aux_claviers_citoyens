package fr.cnd.auxclavierscitoyens.features.jury.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/**
 * Données de création d'un compte jury.
 *
 * @param email      e-mail unique
 * @param motDePasse mot de passe initial conforme à la politique ANSSI (12 à 128 caractères)
 * @param nom        nom d'affichage optionnel
 * @param tournoiIds tournois attribués dès la création (optionnel)
 */
public record CreateJuryRequestDto(
        @NotBlank(message = "L'adresse e-mail est obligatoire.")
        @Email(message = "L'adresse e-mail doit être valide.")
        @Size(max = 255, message = "L'adresse e-mail ne doit pas dépasser 255 caractères.")
        String email,

        @NotBlank(message = "Le mot de passe est obligatoire.")
        @Size(min = 12, max = 128, message = "Le mot de passe doit contenir entre 12 et 128 caractères.")
        String motDePasse,

        @Size(max = 120, message = "Le nom ne doit pas dépasser 120 caractères.")
        String nom,

        List<UUID> tournoiIds
) {
}
