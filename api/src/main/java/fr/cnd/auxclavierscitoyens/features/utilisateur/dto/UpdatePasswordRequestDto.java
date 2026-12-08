package fr.cnd.auxclavierscitoyens.features.utilisateur.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Requête de changement de mot de passe (politique ANSSI : 12 à 128 caractères).
 *
 * @param motDePasseActuel  mot de passe actuel, exigé pour confirmer l'identité
 * @param nouveauMotDePasse nouveau mot de passe en clair
 */
public record UpdatePasswordRequestDto(
        @NotBlank(message = "Le mot de passe actuel est obligatoire.")
        @Size(max = 128, message = "Le mot de passe ne doit pas dépasser 128 caractères.")
        String motDePasseActuel,

        @NotBlank(message = "Le nouveau mot de passe est obligatoire.")
        @Size(min = 12, max = 128, message = "Le mot de passe doit contenir entre 12 et 128 caractères.")
        String nouveauMotDePasse
) {
}
