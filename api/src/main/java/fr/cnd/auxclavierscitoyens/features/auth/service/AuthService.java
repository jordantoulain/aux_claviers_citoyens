package fr.cnd.auxclavierscitoyens.features.auth.service;

import fr.cnd.auxclavierscitoyens.common.DuplicateResourceException;
import fr.cnd.auxclavierscitoyens.common.MessageResponseDto;
import fr.cnd.auxclavierscitoyens.features.auth.dto.AuthUserResponseDto;
import fr.cnd.auxclavierscitoyens.features.auth.dto.LoginRequestDto;
import fr.cnd.auxclavierscitoyens.features.auth.dto.RegisterRequestDto;
import fr.cnd.auxclavierscitoyens.features.auth.model.UserPrincipal;
import fr.cnd.auxclavierscitoyens.features.utilisateur.model.Utilisateur;
import fr.cnd.auxclavierscitoyens.features.utilisateur.repository.UtilisateurRepository;
import fr.cnd.auxclavierscitoyens.features.utilisateur.service.UtilisateurService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service métier d'authentification et de gestion de session HTTP.
 */
@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UtilisateurRepository utilisateurRepository;
    private final UtilisateurService utilisateurService;
    private final PasswordEncoder passwordEncoder;
    private final SecurityContextRepository securityContextRepository;
    private final LoginAttemptService loginAttemptService;

    /**
     * Initialise le service d'authentification.
     *
     * @param authenticationManager     gestionnaire Spring Security
     * @param utilisateurRepository     dépôt utilisateur
     * @param utilisateurService        service utilisateur
     * @param passwordEncoder           encodeur BCrypt
     * @param securityContextRepository persistance du contexte de sécurité en session
     * @param loginAttemptService       limitation des tentatives de connexion
     */
    public AuthService(
            AuthenticationManager authenticationManager,
            UtilisateurRepository utilisateurRepository,
            UtilisateurService utilisateurService,
            PasswordEncoder passwordEncoder,
            SecurityContextRepository securityContextRepository,
            LoginAttemptService loginAttemptService) {
        this.authenticationManager = authenticationManager;
        this.utilisateurRepository = utilisateurRepository;
        this.utilisateurService = utilisateurService;
        this.passwordEncoder = passwordEncoder;
        this.securityContextRepository = securityContextRepository;
        this.loginAttemptService = loginAttemptService;
    }

    /**
     * Authentifie l'utilisateur et stocke le contexte en session.
     *
     * @param request      identifiants
     * @param httpRequest  requête HTTP
     * @param httpResponse réponse HTTP
     * @return profil public connecté
     */
    public AuthUserResponseDto login(
            LoginRequestDto request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        String email = request.email().trim().toLowerCase();
        loginAttemptService.checkNotBlocked(email);
        Authentication auth;
        try {
            auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, request.motDePasse()));
        } catch (AuthenticationException ex) {
            loginAttemptService.recordFailure(email);
            throw ex;
        }
        loginAttemptService.recordSuccess(email);
        saveSession(auth, httpRequest, httpResponse);
        UserPrincipal principal = (UserPrincipal) auth.getPrincipal();
        return getCurrentUserById(principal.getId());
    }

    /**
     * Crée un compte administrateur.
     * <p>
     * La création est réservée aux administrateurs déjà connectés. Seule exception : lorsque
     * aucun compte n'existe encore (premier démarrage), l'inscription anonyme est autorisée afin
     * de créer le compte initial, qui est alors connecté immédiatement. Un administrateur connecté
     * qui crée un compte conserve sa propre session.
     *
     * @param request      données d'inscription
     * @param currentAuth  authentification de l'appelant ({@code null} si anonyme)
     * @param httpRequest  requête HTTP
     * @param httpResponse réponse HTTP
     * @return profil public créé
     * @throws AccessDeniedException si un appelant anonyme tente de créer un compte alors
     *                               qu'un compte existe déjà
     */
    @Transactional
    public AuthUserResponseDto register(
            RegisterRequestDto request,
            Authentication currentAuth,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        boolean callerAuthenticated = isAuthenticated(currentAuth);
        if (!callerAuthenticated && utilisateurRepository.count() > 0) {
            throw new AccessDeniedException(
                    "La création de compte est réservée aux administrateurs connectés.");
        }

        String email = request.email().trim().toLowerCase();
        if (utilisateurRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Un compte utilise déjà cette adresse e-mail.");
        }
        String nom = request.nom() == null || request.nom().isBlank() ? null : request.nom().trim();
        Utilisateur saved = utilisateurRepository.save(
                new Utilisateur(email, passwordEncoder.encode(request.motDePasse()), nom));

        if (!callerAuthenticated) {
            UserPrincipal principal = new UserPrincipal(saved);
            Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
            saveSession(auth, httpRequest, httpResponse);
        }
        return new AuthUserResponseDto(saved.getId(), saved.getEmail(), saved.getNom(), saved.getSourceCatalogue());
    }

    private static boolean isAuthenticated(Authentication authentication) {
        return authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }

    /**
     * Retourne le profil courant de l'utilisateur authentifié.
     *
     * @param authentication authentification active
     * @return profil public à jour
     */
    @Transactional(readOnly = true)
    public AuthUserResponseDto getCurrentUser(Authentication authentication) {
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        return getCurrentUserById(principal.getId());
    }

    private AuthUserResponseDto getCurrentUserById(java.util.UUID userId) {
        Utilisateur user = utilisateurService.findEntityById(userId);
        return new AuthUserResponseDto(user.getId(), user.getEmail(), user.getNom(), user.getSourceCatalogue());
    }

    /**
     * Invalide la session HTTP et efface le contexte de sécurité.
     *
     * @param httpRequest  requête HTTP
     * @param httpResponse réponse HTTP
     * @return confirmation de déconnexion
     */
    public MessageResponseDto logout(HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        SecurityContextHolder.clearContext();
        HttpSession session = httpRequest.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        securityContextRepository.saveContext(SecurityContextHolder.createEmptyContext(), httpRequest, httpResponse);
        return new MessageResponseDto("Déconnexion effectuée avec succès.");
    }

    private void saveSession(
            Authentication authentication,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        // Protection contre la fixation de session : nouvel identifiant à chaque authentification.
        if (httpRequest.getSession(false) != null) {
            httpRequest.changeSessionId();
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, httpRequest, httpResponse);
    }
}
