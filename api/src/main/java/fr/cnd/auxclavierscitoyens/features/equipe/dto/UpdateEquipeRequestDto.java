package fr.cnd.auxclavierscitoyens.features.equipe.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Données de mise à jour d'une équipe dans un tournoi.
 *
 * @param nom      nouveau nom (optionnel)
 * @param urlImage nouvelle URL du logo (optionnelle)
 * @param points   nouveau total de points de tournoi (optionnel)
 */
public record UpdateEquipeRequestDto(
        @Size(max = 150, message = "Le nom ne doit pas dépasser 150 caractères.")
        String nom,

        @Size(max = 500, message = "L'URL de l'image ne doit pas dépasser 500 caractères.")
        @Pattern(
                regexp = "^$|^(/api/avatars/(joueur|equipe)\\?seed=\\S+|https://\\S+)$",
                message = "L'URL doit commencer par https:// ou /api/avatars/ et ne pas contenir d'espace.")
        String urlImage,

        Integer points
) {
}
