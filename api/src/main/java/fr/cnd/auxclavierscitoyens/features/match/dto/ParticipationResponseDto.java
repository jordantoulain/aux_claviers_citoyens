package fr.cnd.auxclavierscitoyens.features.match.dto;

import java.util.UUID;

/**
 * Score d'une équipe participante dans un match.
 *
 * @param equipeId  identifiant de l'équipe
 * @param equipeNom nom de l'équipe
 * @param score     score de l'équipe dans ce match
 */
public record ParticipationResponseDto(UUID equipeId, String equipeNom, int score) {
}
