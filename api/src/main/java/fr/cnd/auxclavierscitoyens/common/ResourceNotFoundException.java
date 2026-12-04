package fr.cnd.auxclavierscitoyens.common;

/**
 * Exception levée lorsqu'une ressource demandée est introuvable.
 */
public class ResourceNotFoundException extends RuntimeException {

    /**
     * Initialise l'exception.
     *
     * @param message description de la ressource absente
     */
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
