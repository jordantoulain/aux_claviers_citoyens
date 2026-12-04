package fr.cnd.auxclavierscitoyens.features.jeu.dto;

import java.util.UUID;

/**
 * Détails d'un évènement.
 *
 * @param id      identifiant UUID
 * @param libelle libellé de l'évènement
 */
public record EvenementResponseDto(UUID id, String libelle) {
}
