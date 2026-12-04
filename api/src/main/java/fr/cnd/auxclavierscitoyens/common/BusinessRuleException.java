package fr.cnd.auxclavierscitoyens.common;

/**
 * Exception levée lorsqu'une règle métier est violée.
 */
public class BusinessRuleException extends RuntimeException {

    /**
     * Initialise l'exception.
     *
     * @param message description de la règle violée
     */
    public BusinessRuleException(String message) {
        super(message);
    }
}
