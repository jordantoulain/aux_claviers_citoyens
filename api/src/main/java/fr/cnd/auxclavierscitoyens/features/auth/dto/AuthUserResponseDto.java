package fr.cnd.auxclavierscitoyens.features.auth.dto;

import fr.cnd.auxclavierscitoyens.features.catalogue.model.SourceCatalogue;

import java.util.UUID;

/**
 * Profil public retourné après authentification.
 *
 * @param id    identifiant UUID
 * @param email adresse e-mail
 * @param nom   nom d'affichage
 * @param sourceCatalogue base de données de jeux choisie pour la recherche
 * @param totpActive      {@code true} si la double authentification TOTP est active
 */
public record AuthUserResponseDto(UUID id, String email, String nom, SourceCatalogue sourceCatalogue,
                                  boolean totpActive) {
}
