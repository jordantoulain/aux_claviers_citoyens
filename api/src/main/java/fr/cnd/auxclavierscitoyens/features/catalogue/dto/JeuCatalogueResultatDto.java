package fr.cnd.auxclavierscitoyens.features.catalogue.dto;

/**
 * Résultat de recherche dans une base de données publique de jeux.
 *
 * @param idExterne   identifiant du jeu dans la source
 * @param titre       nom du jeu
 * @param urlVignette petite image d'aperçu (peut être {@code null})
 */
public record JeuCatalogueResultatDto(String idExterne, String titre, String urlVignette) {
}
