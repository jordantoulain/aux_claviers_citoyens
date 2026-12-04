package fr.cnd.auxclavierscitoyens.features.tournoi.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import fr.cnd.auxclavierscitoyens.features.equipe.dto.EquipeResponseDto;
import fr.cnd.auxclavierscitoyens.features.jeu.dto.JeuSummaryResponseDto;
import fr.cnd.auxclavierscitoyens.features.round.dto.RoundSummaryResponseDto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Détails complets d'un tournoi avec ses équipes et ses rounds.
 *
 * @param id        identifiant UUID
 * @param nom       nom du tournoi
 * @param statut    état actif/inactif
 * @param dateDebut date de début (dd/MM/yyyy)
 * @param dateFin   date de fin (dd/MM/yyyy)
 * @param nbEquipes nombre maximal d'équipes
 * @param jeu       jeu support
 * @param equipes   équipes inscrites
 * @param rounds    rounds du tournoi
 */
public record TournoiDetailResponseDto(
        UUID id,
        String nom,
        boolean statut,
        @JsonFormat(pattern = "dd/MM/yyyy") LocalDate dateDebut,
        @JsonFormat(pattern = "dd/MM/yyyy") LocalDate dateFin,
        int nbEquipes,
        JeuSummaryResponseDto jeu,
        List<EquipeResponseDto> equipes,
        List<RoundSummaryResponseDto> rounds
) {
}
