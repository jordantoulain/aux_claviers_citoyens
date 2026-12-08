package fr.cnd.auxclavierscitoyens.features.catalogue.dto;

import fr.cnd.auxclavierscitoyens.features.catalogue.model.SourceCatalogue;

import java.util.List;

/**
 * Clés API d'une base de données de jeux.
 *
 * @param source     source concernée
 * @param libelle    nom affiché de la source
 * @param disponible {@code true} si toutes les clés requises sont configurées
 * @param champs     état de chaque clé
 */
public record CleApiSourceDto(SourceCatalogue source, String libelle, boolean disponible, List<CleApiChampDto> champs) {
}
