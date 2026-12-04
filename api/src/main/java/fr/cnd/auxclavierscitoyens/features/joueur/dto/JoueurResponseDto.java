package fr.cnd.auxclavierscitoyens.features.joueur.dto;

import java.util.UUID;

/**
 * Représentation publique d'un joueur.
 *
 * @param id        identifiant UUID
 * @param tagname   pseudonyme du joueur
 * @param urlAvatar URL de l'avatar
 */
public record JoueurResponseDto(UUID id, String tagname, String urlAvatar) {
}
