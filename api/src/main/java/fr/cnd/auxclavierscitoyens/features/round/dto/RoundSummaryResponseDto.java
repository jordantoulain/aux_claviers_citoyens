package fr.cnd.auxclavierscitoyens.features.round.dto;

import java.util.List;
import java.util.UUID;

/**
 * Résumé d'un round avec la liste des identifiants de ses matchs.
 *
 * @param id       identifiant UUID du round
 * @param numero   numéro du round
 * @param matchIds identifiants des matchs du round
 */
public record RoundSummaryResponseDto(UUID id, int numero, List<UUID> matchIds) {
}
