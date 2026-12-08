package fr.cnd.auxclavierscitoyens.common;

/**
 * Exception levée lorsqu'un service externe (base de données publique de jeux…) ne répond pas
 * correctement (HTTP 502).
 */
public class ExternalServiceException extends RuntimeException {

    /**
     * Initialise l'exception.
     *
     * @param message description de l'erreur
     * @param cause   cause d'origine (peut être {@code null})
     */
    public ExternalServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
