package fr.cnd.auxclavierscitoyens.features.tournoi.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Données de mise à jour d'un tournoi.
 *
 * @param nom       nouveau nom (optionnel)
 * @param jeuId     nouvel identifiant de jeu (optionnel)
 * @param statut    nouveau statut (optionnel)
 * @param dateDebut nouvelle date de début au format dd/MM/yyyy (optionnelle)
 * @param dateFin   nouvelle date de fin au format dd/MM/yyyy (optionnelle)
 * @param nbEquipes nouvelle capacité d'équipes (optionnelle, au moins 2)
 */
public record UpdateTournoiRequestDto(
        @Size(max = 150, message = "Le nom ne doit pas dépasser 150 caractères.")
        String nom,

        UUID jeuId,
        Boolean statut,

        @JsonFormat(pattern = "dd/MM/yyyy")
        LocalDate dateDebut,

        @JsonFormat(pattern = "dd/MM/yyyy")
        LocalDate dateFin,

        @Min(value = 2, message = "Un tournoi doit comporter au moins 2 équipes.")
        Integer nbEquipes
) {
}
