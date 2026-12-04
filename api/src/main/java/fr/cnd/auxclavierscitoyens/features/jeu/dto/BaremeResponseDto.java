package fr.cnd.auxclavierscitoyens.features.jeu.dto;

import java.util.UUID;

/**
 * Règle de barème associée à un jeu.
 *
 * @param evenementId identifiant de l'évènement
 * @param libelle     libellé de l'évènement
 * @param points      points attribués
 */
public record BaremeResponseDto(UUID evenementId, String libelle, int points) {
}
