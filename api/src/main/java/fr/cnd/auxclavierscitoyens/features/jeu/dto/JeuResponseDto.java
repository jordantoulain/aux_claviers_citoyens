package fr.cnd.auxclavierscitoyens.features.jeu.dto;

import java.util.List;
import java.util.UUID;

/**
 * Détails d'un jeu incluant ses barèmes.
 *
 * @param id       identifiant UUID
 * @param titre    titre du jeu
 * @param urlImage URL de l'image
 * @param urlBanniere URL de la bannière
 * @param baremes  barèmes associés
 */
public record JeuResponseDto(
        UUID id, String titre, String urlImage, String urlBanniere, List<BaremeResponseDto> baremes) {
}
