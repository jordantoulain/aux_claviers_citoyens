package fr.cnd.auxclavierscitoyens.features.match.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Données de mise à jour du score d'une équipe dans un match.
 *
 * @param equipeId identifiant de l'équipe concernée
 * @param score    nouveau score
 */
public record UpdateMatchScoreRequestDto(
        @NotNull(message = "L'identifiant de l'équipe est obligatoire.")
        UUID equipeId,

        @NotNull(message = "Le score est obligatoire.")
        @Min(value = 0, message = "Le score doit être positif ou nul.")
        Integer score
) {
}
