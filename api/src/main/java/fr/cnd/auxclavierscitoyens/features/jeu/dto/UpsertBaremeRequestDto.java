package fr.cnd.auxclavierscitoyens.features.jeu.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Requête d'attribution de points à un évènement pour un jeu.
 *
 * @param points nombre de points
 */
public record UpsertBaremeRequestDto(
        @NotNull(message = "Le nombre de points est obligatoire.")
        Integer points
) {
}
