package fr.cnd.auxclavierscitoyens.features.catalogue.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Map;

/**
 * Nouvelles valeurs de clés API d'une source. Un champ absent ou vide conserve la valeur actuelle.
 *
 * @param valeurs valeurs par nom de champ (ex. {@code apiKey}, {@code clientId}, {@code clientSecret})
 */
public record EnregistrerClesApiRequestDto(
        @NotEmpty(message = "Aucune clé à enregistrer.")
        @Size(max = 5, message = "Trop de champs.")
        Map<String, @Size(max = 500, message = "Une clé ne doit pas dépasser 500 caractères.") String> valeurs
) {
}
