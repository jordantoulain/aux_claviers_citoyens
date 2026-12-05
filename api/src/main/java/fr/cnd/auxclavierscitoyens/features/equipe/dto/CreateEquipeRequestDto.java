package fr.cnd.auxclavierscitoyens.features.equipe.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Données d'inscription d'une équipe à un tournoi.
 *
 * @param nom      nom de l'équipe
 * @param urlImage URL du logo (optionnelle)
 */
public record CreateEquipeRequestDto(
        @NotBlank(message = "Le nom de l'équipe est obligatoire.")
        @Size(max = 150, message = "Le nom ne doit pas dépasser 150 caractères.")
        String nom,

        @Size(max = 500, message = "L'URL de l'image ne doit pas dépasser 500 caractères.")
        @Pattern(
                regexp = "^$|^(/api/avatars/(joueur|equipe)\\?seed=\\S+|https://\\S+)$",
                message = "L'URL doit commencer par https:// ou /api/avatars/ et ne pas contenir d'espace.")
        String urlImage
) {
}
