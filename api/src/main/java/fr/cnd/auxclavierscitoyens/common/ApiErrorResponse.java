package fr.cnd.auxclavierscitoyens.common;

import java.time.Instant;
import java.util.List;

/**
 * Réponse JSON normalisée en cas d'erreur HTTP.
 *
 * @param timestamp horodatage UTC
 * @param status    code HTTP
 * @param error     libellé HTTP
 * @param message   message explicatif
 * @param path      URI de la requête
 * @param details   erreurs de validation par champ
 */
public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldValidationError> details
) {

    /**
     * Erreur de validation d'un champ d'entrée.
     *
     * @param field   nom du champ
     * @param message raison du rejet
     */
    public record FieldValidationError(String field, String message) {
    }
}
