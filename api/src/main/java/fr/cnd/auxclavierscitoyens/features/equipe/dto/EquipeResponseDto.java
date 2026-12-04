package fr.cnd.auxclavierscitoyens.features.equipe.dto;

import fr.cnd.auxclavierscitoyens.features.joueur.dto.JoueurResponseDto;

import java.util.List;
import java.util.UUID;

/**
 * Détails d'une équipe inscrite à un tournoi.
 *
 * @param id        identifiant UUID
 * @param nom       nom de l'équipe
 * @param urlImage  URL du logo
 * @param points    points de classement du tournoi
 * @param tournoiId identifiant du tournoi parent
 * @param joueurs   liste des joueurs membres
 */
public record EquipeResponseDto(
        UUID id,
        String nom,
        String urlImage,
        int points,
        UUID tournoiId,
        List<JoueurResponseDto> joueurs
) {
}
