package fr.cnd.auxclavierscitoyens.features.utilisateur.dto;

import fr.cnd.auxclavierscitoyens.features.catalogue.model.SourceCatalogue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/**
 * Données de mise à jour d'un utilisateur.
 *
 * @param email nouvel e-mail (optionnel)
 * @param nom   nouveau nom (optionnel)
 * @param sourceCatalogue base de données de jeux utilisée pour la recherche (optionnelle)
 */
public record UpdateUtilisateurRequestDto(
        @Email(message = "L'adresse e-mail doit être valide.")
        @Size(max = 255, message = "L'adresse e-mail ne doit pas dépasser 255 caractères.")
        String email,

        @Size(max = 120, message = "Le nom ne doit pas dépasser 120 caractères.")
        String nom,

        SourceCatalogue sourceCatalogue
) {
}
