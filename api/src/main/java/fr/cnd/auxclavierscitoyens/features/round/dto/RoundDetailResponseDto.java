package fr.cnd.auxclavierscitoyens.features.round.dto;

import fr.cnd.auxclavierscitoyens.features.match.dto.MatchResponseDto;

import java.util.List;
import java.util.UUID;

/**
 * Détails complets d'un round et de ses matchs.
 *
 * @param id        identifiant UUID
 * @param numero    numéro du round
 * @param tournoiId identifiant du tournoi parent
 * @param matches   liste des matchs du round
 */
public record RoundDetailResponseDto(UUID id, int numero, UUID tournoiId, List<MatchResponseDto> matches) {
}
