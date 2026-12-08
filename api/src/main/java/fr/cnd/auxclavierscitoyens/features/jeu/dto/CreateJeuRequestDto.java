package fr.cnd.auxclavierscitoyens.features.jeu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Données de création d'un jeu.
 *
 * @param titre    titre unique
 * @param urlImage    URL de l'image
 * @param urlBanniere URL de la bannière (optionnelle)
 */
public record CreateJeuRequestDto(
        @NotBlank(message = "Le titre du jeu est obligatoire.")
        @Size(max = 150, message = "Le titre ne doit pas dépasser 150 caractères.")
        String titre,

        @NotBlank(message = "L'URL de l'image est obligatoire.")
        @Size(max = 500, message = "L'URL ne doit pas dépasser 500 caractères.")
        @Pattern(regexp = "^$|^https://\\S+$", message = "L'URL doit commencer par https:// et ne pas contenir d'espace.")
        String urlImage,

        @Size(max = 500, message = "L'URL de la bannière ne doit pas dépasser 500 caractères.")
        @Pattern(regexp = "^$|^https://\\S+$", message = "L'URL doit commencer par https:// et ne pas contenir d'espace.")
        String urlBanniere
) {
}
