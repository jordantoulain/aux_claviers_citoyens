package fr.cnd.auxclavierscitoyens.features.tournoi.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Données de création d'un tournoi.
 *
 * @param nom       nom du tournoi
 * @param jeuId     identifiant du jeu associé
 * @param nbEquipes nombre maximal d'équipes (au moins 2)
 * @param statut    statut actif/inactif (optionnel, défaut false)
 * @param dateDebut date de début au format dd/MM/yyyy (optionnelle)
 * @param dateFin   date de fin au format dd/MM/yyyy (optionnelle)
 */
public record CreateTournoiRequestDto(
        @NotBlank(message = "Le nom du tournoi est obligatoire.")
        @Size(max = 150, message = "Le nom ne doit pas dépasser 150 caractères.")
        String nom,

        @NotNull(message = "L'identifiant du jeu est obligatoire.")
        UUID jeuId,

        @NotNull(message = "Le nombre d'équipes est obligatoire.")
        @Min(value = 2, message = "Un tournoi doit comporter au moins 2 équipes.")
        Integer nbEquipes,

        Boolean statut,

        @JsonFormat(pattern = "dd/MM/yyyy")
        LocalDate dateDebut,

        @JsonFormat(pattern = "dd/MM/yyyy")
        LocalDate dateFin
) {
}
