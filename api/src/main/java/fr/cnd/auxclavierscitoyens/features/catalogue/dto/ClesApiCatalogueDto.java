package fr.cnd.auxclavierscitoyens.features.catalogue.dto;

import java.util.List;

/**
 * État des clés API des bases de données de jeux (les valeurs ne sont jamais renvoyées).
 *
 * @param saisiePossible {@code true} si le serveur peut chiffrer les clés saisies
 *                       ({@code APP_ENCRYPTION_KEY} configurée)
 * @param sources        sources qui nécessitent une clé
 */
public record ClesApiCatalogueDto(boolean saisiePossible, List<CleApiSourceDto> sources) {
}
