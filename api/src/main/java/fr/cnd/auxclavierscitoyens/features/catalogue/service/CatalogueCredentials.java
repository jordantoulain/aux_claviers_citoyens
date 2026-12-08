package fr.cnd.auxclavierscitoyens.features.catalogue.service;

import fr.cnd.auxclavierscitoyens.features.catalogue.model.CleCatalogue;

/**
 * Fournit la valeur courante d'une clé API de catalogue.
 */
@FunctionalInterface
public interface CatalogueCredentials {

    /**
     * @param cle clé demandée
     * @return valeur en clair, ou chaîne vide si la clé n'est pas configurée
     */
    String valeur(CleCatalogue cle);
}
