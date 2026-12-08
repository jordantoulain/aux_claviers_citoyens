package fr.cnd.auxclavierscitoyens.features.auth.model;

import fr.cnd.auxclavierscitoyens.features.utilisateur.model.RoleUtilisateur;
import fr.cnd.auxclavierscitoyens.features.utilisateur.model.Utilisateur;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.io.Serial;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Principal Spring Security stocké dans la session HTTP.
 * <p>
 * Tant que la double authentification obligatoire n'est pas configurée, le principal ne porte que
 * l'autorité {@link #AUTORITE_ENROLEMENT_TOTP} : seuls le profil courant et l'activation du TOTP
 * sont alors accessibles.
 */
public class UserPrincipal implements UserDetails {

    @Serial
    private static final long serialVersionUID = 2L;

    /** Autorité d'une session dont le compte doit encore configurer la double authentification. */
    public static final String AUTORITE_ENROLEMENT_TOTP = "ROLE_ENROLEMENT_TOTP";

    private final UUID id;
    private final String email;
    private final String password;
    private final String nom;
    private final RoleUtilisateur role;
    private final boolean enrolementTotpRequis;

    /**
     * Construit un principal à partir d'un {@link Utilisateur}.
     *
     * @param utilisateur          compte persisté
     * @param enrolementTotpRequis {@code true} si le compte doit configurer le TOTP avant tout accès
     */
    public UserPrincipal(Utilisateur utilisateur, boolean enrolementTotpRequis) {
        this.id = utilisateur.getId();
        this.email = utilisateur.getEmail();
        this.password = utilisateur.getMotDePasse();
        this.nom = utilisateur.getNom();
        this.role = utilisateur.getRole();
        this.enrolementTotpRequis = enrolementTotpRequis;
    }

    /**
     * @return identifiant UUID
     */
    public UUID getId() {
        return id;
    }

    /**
     * @return adresse e-mail
     */
    public String getEmail() {
        return email;
    }

    /**
     * @return nom d'affichage
     */
    public String getNom() {
        return nom;
    }

    /**
     * @return rôle du compte
     */
    public RoleUtilisateur getRole() {
        return role;
    }

    /**
     * @return {@code true} si la session est limitée à l'enrôlement TOTP
     */
    public boolean isEnrolementTotpRequis() {
        return enrolementTotpRequis;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        if (enrolementTotpRequis) {
            return List.of(new SimpleGrantedAuthority(AUTORITE_ENROLEMENT_TOTP));
        }
        return List.of(new SimpleGrantedAuthority(role.autorite()));
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }
}
