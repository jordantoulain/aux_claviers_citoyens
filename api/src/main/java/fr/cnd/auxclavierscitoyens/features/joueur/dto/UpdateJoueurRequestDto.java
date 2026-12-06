package fr.cnd.auxclavierscitoyens.features.joueur.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Données de modification d'un joueur.
 *
 * @param tagname   nouveau pseudonyme (optionnel)
 * @param urlAvatar nouvelle URL d'avatar (optionnelle)
 */
public record UpdateJoueurRequestDto(
        @Size(max = 100, message = "Le tagname ne doit pas dépasser 100 caractères.")
        String tagname,

        @Size(max = 500, message = "L'URL de l'avatar ne doit pas dépasser 500 caractères.")
        @Pattern(
                regexp = "^$|^(/api/avatars/(joueur|equipe)\\?seed=\\S+|https://\\S+)$",
                message = "L'URL doit commencer par https:// ou /api/avatars/ et ne pas contenir d'espace.")
        String urlAvatar
) {
}
