package fr.cnd.auxclavierscitoyens.features.match.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/**
 * Données de création d'un match dans un round.
 *
 * @param id        identifiant UUID optionnel fourni par le client
 * @param numero    numéro du match
 * @param equipeIds identifiants d'au moins 2 équipes participantes
 */
public record CreateMatchRequestDto(
        UUID id,

        @NotNull(message = "Le numéro du match est obligatoire.")
        @Min(value = 1, message = "Le numéro du match doit être supérieur ou égal à 1.")
        Integer numero,

        @NotNull(message = "La liste des équipes est obligatoire.")
        @Size(min = 2, message = "Un match doit opposer au moins 2 équipes.")
        List<UUID> equipeIds
) {
}
