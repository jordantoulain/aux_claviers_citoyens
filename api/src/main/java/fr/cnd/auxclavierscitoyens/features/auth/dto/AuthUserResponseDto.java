package fr.cnd.auxclavierscitoyens.features.auth.dto;

import fr.cnd.auxclavierscitoyens.features.catalogue.model.SourceCatalogue;
import fr.cnd.auxclavierscitoyens.features.utilisateur.model.RoleUtilisateur;

import java.util.List;
import java.util.UUID;

/**
 * Profil public retourné après authentification.
 *
 * @param id                identifiant UUID
 * @param email             adresse e-mail
 * @param nom               nom d'affichage
 * @param sourceCatalogue   base de données de jeux choisie pour la recherche
 * @param totpActive        {@code true} si la double authentification TOTP est active
 * @param role              rôle du compte (administrateur ou jury)
 * @param totpObligatoire   {@code true} si la double authentification est imposée (elle doit alors
 *                          être configurée avant tout autre accès et ne peut plus être désactivée)
 * @param tournoisAttribues identifiants des tournois attribués (comptes jury)
 */
public record AuthUserResponseDto(UUID id, String email, String nom, SourceCatalogue sourceCatalogue,
                                  boolean totpActive, RoleUtilisateur role, boolean totpObligatoire,
                                  List<UUID> tournoisAttribues) {
}
