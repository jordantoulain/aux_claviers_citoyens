package fr.cnd.auxclavierscitoyens.features.jury.dto;

import java.util.List;
import java.util.UUID;

/**
 * Compte jury et tournois qui lui sont attribués.
 *
 * @param id         identifiant UUID
 * @param email      adresse e-mail
 * @param nom        nom d'affichage
 * @param totpActive {@code true} si le jury a configuré sa double authentification
 * @param tournois   tournois attribués, triés par nom
 */
public record JuryResponseDto(UUID id, String email, String nom, boolean totpActive,
                              List<TournoiAttribueDto> tournois) {
}
