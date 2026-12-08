package fr.cnd.auxclavierscitoyens.features.utilisateur.dto;

import fr.cnd.auxclavierscitoyens.features.catalogue.model.SourceCatalogue;

import java.util.UUID;

/**
 * Informations publiques d'un utilisateur (sans mot de passe).
 *
 * @param id    identifiant UUID
 * @param email adresse e-mail
 * @param nom   nom d'affichage
 * @param sourceCatalogue base de données de jeux choisie pour la recherche
 */
public record UtilisateurResponseDto(UUID id, String email, String nom, SourceCatalogue sourceCatalogue) {
}
