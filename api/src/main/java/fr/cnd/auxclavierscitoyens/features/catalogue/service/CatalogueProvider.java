package fr.cnd.auxclavierscitoyens.features.catalogue.service;

import fr.cnd.auxclavierscitoyens.features.catalogue.dto.JeuCatalogueDetailDto;
import fr.cnd.auxclavierscitoyens.features.catalogue.dto.JeuCatalogueResultatDto;
import fr.cnd.auxclavierscitoyens.features.catalogue.model.SourceCatalogue;

import java.util.List;

/**
 * Connecteur vers une base de données publique de jeux vidéo.
 */
public interface CatalogueProvider {

    /** Nombre maximal de résultats renvoyés par une recherche. */
    int MAX_RESULTATS = 10;

    /**
     * @return source implémentée par ce connecteur
     */
    SourceCatalogue source();

    /**
     * @return {@code true} si le connecteur est utilisable (clés API présentes le cas échéant)
     */
    boolean isConfigured();

    /**
     * Recherche des jeux par nom.
     *
     * @param query texte recherché
     * @return au plus {@link #MAX_RESULTATS} résultats
     */
    List<JeuCatalogueResultatDto> rechercher(String query);

    /**
     * Récupère le nom, l'image et la bannière d'un jeu.
     *
     * @param idExterne identifiant numérique du jeu dans la source
     * @return informations du jeu
     */
    JeuCatalogueDetailDto details(String idExterne);
}
