package fr.cnd.auxclavierscitoyens.features.auth.dto;

import java.util.UUID;

/**
 * Profil public retourné après authentification.
 *
 * @param id    identifiant UUID
 * @param email adresse e-mail
 * @param nom   nom d'affichage
 */
public record AuthUserResponseDto(UUID id, String email, String nom) {
}
