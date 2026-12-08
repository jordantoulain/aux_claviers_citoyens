package fr.cnd.auxclavierscitoyens.features.catalogue.service;

import fr.cnd.auxclavierscitoyens.common.BusinessRuleException;
import fr.cnd.auxclavierscitoyens.common.ExternalServiceException;
import fr.cnd.auxclavierscitoyens.features.catalogue.model.SourceCatalogue;
import org.springframework.web.client.RestClientException;

import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * Utilitaires communs aux connecteurs de catalogues de jeux.
 */
final class CatalogueSupport {

    private static final Pattern NUMERIC_ID = Pattern.compile("^[0-9]{1,12}$");
    private static final int MAX_URL_LENGTH = 500;

    private CatalogueSupport() {
    }

    /**
     * Exécute un appel HTTP externe en convertissant les erreurs réseau en erreur 502.
     */
    static <T> T call(SourceCatalogue source, Supplier<T> request) {
        try {
            T result = request.get();
            if (result == null) {
                throw new ExternalServiceException("Réponse vide de " + source.getLibelle() + ".", null);
            }
            return result;
        } catch (RestClientException ex) {
            throw new ExternalServiceException(
                    "Le service " + source.getLibelle() + " est indisponible pour le moment.", ex);
        }
    }

    /**
     * Refuse tout identifiant externe non numérique (évite toute injection dans les URL appelées).
     */
    static void requireNumericId(String idExterne) {
        if (idExterne == null || !NUMERIC_ID.matcher(idExterne).matches()) {
            throw new BusinessRuleException("Identifiant de jeu externe invalide.");
        }
    }

    /**
     * Ne conserve que les URL https:// compatibles avec la validation des jeux.
     */
    static String httpsOrNull(String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        String trimmed = url.trim();
        if (!trimmed.startsWith("https://") || trimmed.length() > MAX_URL_LENGTH
                || trimmed.chars().anyMatch(Character::isWhitespace)) {
            return null;
        }
        return trimmed;
    }

    /**
     * Retourne la première URL https:// valide parmi les candidates.
     */
    static String firstHttps(String... candidates) {
        for (String candidate : candidates) {
            String url = httpsOrNull(candidate);
            if (url != null) {
                return url;
            }
        }
        return null;
    }

    static String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
