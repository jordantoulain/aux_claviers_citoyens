package fr.cnd.auxclavierscitoyens.common;

/**
 * Exception levée en cas de conflit d'unicité sur une ressource.
 */
public class DuplicateResourceException extends RuntimeException {

    /**
     * Initialise l'exception.
     *
     * @param message description du conflit
     */
    public DuplicateResourceException(String message) {
        super(message);
    }
}
