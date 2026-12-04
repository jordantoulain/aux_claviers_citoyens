package fr.cnd.auxclavierscitoyens.features.match.dto;

import java.util.List;
import java.util.UUID;

/**
 * Détails d'un match et des participations associées.
 *
 * @param id             identifiant UUID du match
 * @param numero         numéro du match
 * @param roundId        identifiant du round parent
 * @param participations équipes participantes et leurs scores
 */
public record MatchResponseDto(
        UUID id,
        int numero,
        UUID roundId,
        List<ParticipationResponseDto> participations
) {
}
