package fr.cnd.auxclavierscitoyens.features.utilisateur.model;

/**
 * Rôle d'un compte du back-office.
 */
public enum RoleUtilisateur {

    /** Administrateur : accès complet (jeux, barèmes, tournois, comptes). */
    ADMIN,

    /** Jury : gère les équipes et leurs joueurs sur les seuls tournois qui lui sont attribués. */
    JURY;

    /**
     * @return autorité Spring Security correspondante ({@code ROLE_ADMIN} ou {@code ROLE_JURY})
     */
    public String autorite() {
        return "ROLE_" + name();
    }
}
