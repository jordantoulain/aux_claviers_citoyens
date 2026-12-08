package fr.cnd.auxclavierscitoyens.features.jury.dto;

import java.util.UUID;

/**
 * Tournoi attribué à un jury.
 *
 * @param id  identifiant du tournoi
 * @param nom nom du tournoi
 */
public record TournoiAttribueDto(UUID id, String nom) {
}
