package fr.cnd.auxclavierscitoyens.features.jeu.dto;

import java.util.UUID;

/**
 * Résumé d'un jeu vidéo.
 *
 * @param id       identifiant UUID
 * @param titre    titre du jeu
 * @param urlImage URL de l'image
 * @param urlBanniere URL de la bannière
 */
public record JeuSummaryResponseDto(UUID id, String titre, String urlImage, String urlBanniere) {
}
