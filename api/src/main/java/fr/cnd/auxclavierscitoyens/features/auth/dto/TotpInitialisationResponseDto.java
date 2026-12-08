package fr.cnd.auxclavierscitoyens.features.auth.dto;

/**
 * Informations d'enrôlement à saisir dans l'application d'authentification.
 *
 * @param secret     secret Base32 (saisie manuelle)
 * @param otpauthUri URI {@code otpauth://} encodée dans le QR code
 * @param qrCode     QR code SVG sous forme d'URI {@code data:}
 */
public record TotpInitialisationResponseDto(String secret, String otpauthUri, String qrCode) {
}
