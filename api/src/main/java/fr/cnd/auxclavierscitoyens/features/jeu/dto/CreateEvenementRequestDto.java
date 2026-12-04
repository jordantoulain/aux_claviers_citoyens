package fr.cnd.auxclavierscitoyens.features.jeu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Données de création d'un évènement.
 *
 * @param libelle libellé unique
 */
public record CreateEvenementRequestDto(
        @NotBlank(message = "Le libellé de l'évènement est obligatoire.")
        @Size(max = 150, message = "Le libellé ne doit pas dépasser 150 caractères.")
        String libelle
) {
}
