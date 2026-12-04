package fr.cnd.auxclavierscitoyens.features.tournoi.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import fr.cnd.auxclavierscitoyens.features.jeu.dto.JeuSummaryResponseDto;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Résumé d'un tournoi pour les vues de liste.
 *
 * @param id        identifiant UUID
 * @param nom       nom du tournoi
 * @param statut    état actif/inactif
 * @param dateDebut date de début (dd/MM/yyyy)
 * @param dateFin   date de fin (dd/MM/yyyy)
 * @param nbEquipes nombre maximal d'équipes
 * @param jeu       jeu support
 */
public record TournoiSummaryResponseDto(
        UUID id,
        String nom,
        boolean statut,
        @JsonFormat(pattern = "dd/MM/yyyy") LocalDate dateDebut,
        @JsonFormat(pattern = "dd/MM/yyyy") LocalDate dateFin,
        int nbEquipes,
        JeuSummaryResponseDto jeu
) {
}
