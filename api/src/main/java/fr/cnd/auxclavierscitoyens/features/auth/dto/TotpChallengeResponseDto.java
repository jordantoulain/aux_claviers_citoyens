package fr.cnd.auxclavierscitoyens.features.auth.dto;

/**
 * Réponse de connexion lorsque le mot de passe est correct mais qu'un code TOTP est requis.
 *
 * @param totpRequis toujours {@code true}
 * @param message    consigne affichable
 */
public record TotpChallengeResponseDto(boolean totpRequis, String message) {
}
