package fr.cnd.auxclavierscitoyens.features.utilisateur.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Requête de changement de mot de passe (8 à 48 caractères).
 *
 * @param motDePasseActuel  mot de passe actuel, exigé pour confirmer l'identité
 * @param nouveauMotDePasse nouveau mot de passe en clair
 */
public record UpdatePasswordRequestDto(
        @NotBlank(message = "Le mot de passe actuel est obligatoire.")
        @Size(max = 48, message = "Le mot de passe ne doit pas dépasser 48 caractères.")
        String motDePasseActuel,

        @NotBlank(message = "Le nouveau mot de passe est obligatoire.")
        @Size(min = 8, max = 48, message = "Le mot de passe doit contenir entre 8 et 48 caractères.")
        String nouveauMotDePasse
) {
}
