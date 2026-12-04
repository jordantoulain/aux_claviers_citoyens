package fr.cnd.auxclavierscitoyens.common;

/**
 * Exception levée lorsqu'un client dépasse le nombre de tentatives autorisées (HTTP 429).
 */
public class TooManyRequestsException extends RuntimeException {

    /**
     * Initialise l'exception.
     *
     * @param message description du blocage
     */
    public TooManyRequestsException(String message) {
        super(message);
    }
}
