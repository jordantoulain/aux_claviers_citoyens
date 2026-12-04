package fr.cnd.auxclavierscitoyens.features.utilisateur.dto;

import java.util.UUID;

/**
 * Informations publiques d'un utilisateur (sans mot de passe).
 *
 * @param id    identifiant UUID
 * @param email adresse e-mail
 * @param nom   nom d'affichage
 */
public record UtilisateurResponseDto(UUID id, String email, String nom) {
}
