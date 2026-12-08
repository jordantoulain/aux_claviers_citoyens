package fr.cnd.auxclavierscitoyens.features.auth.service;

import fr.cnd.auxclavierscitoyens.features.utilisateur.model.Utilisateur;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Politique de double authentification : lorsqu'elle est obligatoire (par défaut), un compte
 * sans TOTP actif n'accède qu'à son enrôlement et ne peut plus désactiver le TOTP.
 */
@Component
public class PolitiqueDoubleAuthentification {

    private final boolean obligatoire;

    /**
     * Initialise la politique.
     *
     * @param obligatoire {@code true} pour imposer le TOTP à tous les comptes
     */
    public PolitiqueDoubleAuthentification(
            @Value("${app.security.totp.obligatoire:true}") boolean obligatoire) {
        this.obligatoire = obligatoire;
    }

    /**
     * @return {@code true} si la double authentification est obligatoire
     */
    public boolean isObligatoire() {
        return obligatoire;
    }

    /**
     * @param utilisateur compte à évaluer
     * @return {@code true} si le compte doit configurer le TOTP avant tout autre accès
     */
    public boolean enrolementRequis(Utilisateur utilisateur) {
        return obligatoire && !utilisateur.isTotpActive();
    }
}
