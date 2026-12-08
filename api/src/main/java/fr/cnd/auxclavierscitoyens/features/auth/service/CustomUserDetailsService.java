package fr.cnd.auxclavierscitoyens.features.auth.service;

import fr.cnd.auxclavierscitoyens.features.auth.model.UserPrincipal;
import fr.cnd.auxclavierscitoyens.features.utilisateur.model.Utilisateur;
import fr.cnd.auxclavierscitoyens.features.utilisateur.repository.UtilisateurRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Charge un {@link UserPrincipal} pour Spring Security à partir de l'adresse e-mail.
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UtilisateurRepository utilisateurRepository;
    private final PolitiqueDoubleAuthentification politiqueDoubleAuthentification;

    /**
     * Initialise le service.
     *
     * @param utilisateurRepository           dépôt JPA utilisateur
     * @param politiqueDoubleAuthentification politique de double authentification
     */
    public CustomUserDetailsService(
            UtilisateurRepository utilisateurRepository,
            PolitiqueDoubleAuthentification politiqueDoubleAuthentification) {
        this.utilisateurRepository = utilisateurRepository;
        this.politiqueDoubleAuthentification = politiqueDoubleAuthentification;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Utilisateur utilisateur = utilisateurRepository.findByEmailIgnoreCase(username.trim())
                .orElseThrow(() -> new UsernameNotFoundException("Compte introuvable : " + username));
        return new UserPrincipal(utilisateur, politiqueDoubleAuthentification.enrolementRequis(utilisateur));
    }
}
