package fr.cnd.auxclavierscitoyens.features.catalogue.dto;

import fr.cnd.auxclavierscitoyens.features.catalogue.model.SourceCatalogue;

/**
 * Source de jeux proposée dans les paramètres du compte.
 *
 * @param code       identifiant de la source
 * @param libelle    nom affiché
 * @param disponible {@code true} si la source est utilisable (clé API présente le cas échéant)
 */
public record SourceCatalogueDto(SourceCatalogue code, String libelle, boolean disponible) {
}
