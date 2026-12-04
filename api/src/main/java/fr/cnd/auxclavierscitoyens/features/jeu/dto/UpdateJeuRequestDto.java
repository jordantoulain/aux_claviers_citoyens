package fr.cnd.auxclavierscitoyens.features.jeu.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Données de mise à jour d'un jeu.
 *
 * @param titre    nouveau titre (optionnel)
 * @param urlImage nouvelle URL d'image (optionnelle)
 */
public record UpdateJeuRequestDto(
        @Size(max = 150, message = "Le titre ne doit pas dépasser 150 caractères.")
        String titre,

        @Size(max = 500, message = "L'URL ne doit pas dépasser 500 caractères.")
        @Pattern(regexp = "^$|^https://\\S+$", message = "L'URL doit commencer par https:// et ne pas contenir d'espace.")
        String urlImage
) {
}
