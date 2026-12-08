package fr.cnd.auxclavierscitoyens.features.catalogue.dto;

import fr.cnd.auxclavierscitoyens.features.catalogue.model.SourceCatalogue;

/**
 * Informations d'un jeu récupérées depuis une base de données publique.
 *
 * @param source      source interrogée
 * @param idExterne   identifiant du jeu dans la source
 * @param titre       nom du jeu
 * @param urlImage    image principale (peut être {@code null})
 * @param urlBanniere bannière large (peut être {@code null})
 */
public record JeuCatalogueDetailDto(
        SourceCatalogue source,
        String idExterne,
        String titre,
        String urlImage,
        String urlBanniere) {
}
