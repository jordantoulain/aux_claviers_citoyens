package fr.cnd.auxclavierscitoyens.features.round.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Élément de création d'un round dans un tournoi.
 *
 * @param id     identifiant UUID optionnel fourni par le client
 * @param numero numéro du round
 */
public record CreateRoundItemRequestDto(
        UUID id,

        @NotNull(message = "Le numéro du round est obligatoire.")
        @Min(value = 1, message = "Le numéro du round doit être supérieur ou égal à 1.")
        Integer numero
) {
}
