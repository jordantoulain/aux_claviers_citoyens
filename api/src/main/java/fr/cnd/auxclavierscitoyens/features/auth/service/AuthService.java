package fr.cnd.auxclavierscitoyens.features.auth.service;

import fr.cnd.auxclavierscitoyens.common.DuplicateResourceException;
import fr.cnd.auxclavierscitoyens.common.MessageResponseDto;
import fr.cnd.auxclavierscitoyens.features.auth.dto.AuthUserResponseDto;
import fr.cnd.auxclavierscitoyens.features.auth.dto.LoginRequestDto;
import fr.cnd.auxclavierscitoyens.features.auth.dto.RegisterRequestDto;
import fr.cnd.auxclavierscitoyens.features.auth.model.UserPrincipal;
import fr.cnd.auxclavierscitoyens.features.utilisateur.model.RoleUtilisateur;
import fr.cnd.auxclavierscitoyens.features.utilisateur.model.Utilisateur;
import fr.cnd.auxclavierscitoyens.features.utilisateur.repository.UtilisateurRepository;
import fr.cnd.auxclavierscitoyens.features.utilisateur.service.UtilisateurService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.Serializable;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Service métier d'authentification et de gestion de session HTTP.
 * <p>
 * Lorsque la double authentification est active, la connexion se fait en deux étapes :
 * le mot de passe ouvre une étape intermédiaire (non authentifiée, valable 5 minutes) qui
 * doit être validée par un code TOTP ou un code de secours.
 */
@Service
public class AuthService {

    /** Attribut de session portant l'étape intermédiaire de connexion (mot de passe validé). */
    static final String PENDING_TOTP_ATTRIBUTE = "AUTH_TOTP_EN_ATTENTE";

    private static final Duration PENDING_TOTP_TTL = Duration.ofMinutes(5);

    private final AuthenticationManager authenticationManager;
    private final UtilisateurRepository utilisateurRepository;
    private final UtilisateurService utilisateurService;
    private final PasswordEncoder passwordEncoder;
    private final SecurityContextRepository securityContextRepository;
    private final LoginAttemptService loginAttemptService;
    private final PasswordPolicy passwordPolicy;
    private final DoubleAuthentificationService doubleAuthentificationService;
    private final PolitiqueDoubleAuthentification politiqueDoubleAuthentification;

    /**
     * Résultat de la première étape de connexion.
     *
     * @param utilisateur profil connecté ({@code null} si un code TOTP est requis)
     * @param totpRequis  {@code true} si un code TOTP doit encore être saisi
     */
    public record LoginResult(AuthUserResponseDto utilisateur, boolean totpRequis) {
    }

    private record PendingTotpLogin(UUID userId, String email, Instant expiresAt) implements Serializable {
    }

    /**
     * Initialise le service d'authentification.
     *
     * @param authenticationManager         gestionnaire Spring Security
     * @param utilisateurRepository         dépôt utilisateur
     * @param utilisateurService            service utilisateur
     * @param passwordEncoder               encodeur de mots de passe (Argon2id)
     * @param securityContextRepository     persistance du contexte de sécurité en session
     * @param loginAttemptService           limitation des tentatives de connexion
     * @param passwordPolicy                politique de mot de passe
     * @param doubleAuthentificationService vérification du second facteur
     * @param politiqueDoubleAuthentification politique de double authentification obligatoire
     */
    public AuthService(
            AuthenticationManager authenticationManager,
            UtilisateurRepository utilisateurRepository,
            UtilisateurService utilisateurService,
            PasswordEncoder passwordEncoder,
            SecurityContextRepository securityContextRepository,
            LoginAttemptService loginAttemptService,
            PasswordPolicy passwordPolicy,
            DoubleAuthentificationService doubleAuthentificationService,
            PolitiqueDoubleAuthentification politiqueDoubleAuthentification) {
        this.authenticationManager = authenticationManager;
        this.utilisateurRepository = utilisateurRepository;
        this.utilisateurService = utilisateurService;
        this.passwordEncoder = passwordEncoder;
        this.securityContextRepository = securityContextRepository;
        this.loginAttemptService = loginAttemptService;
        this.passwordPolicy = passwordPolicy;
        this.doubleAuthentificationService = doubleAuthentificationService;
        this.politiqueDoubleAuthentification = politiqueDoubleAuthentification;
    }

    /**
     * Vérifie le mot de passe. Sans double authentification, la session est ouverte ;
     * sinon une étape intermédiaire est enregistrée et un code TOTP est attendu.
     *
     * @param request      identifiants
     * @param httpRequest  requête HTTP
     * @param httpResponse réponse HTTP
     * @return profil connecté, ou indication qu'un code TOTP est requis
     */
    public LoginResult login(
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
        UserPrincipal principal = (UserPrincipal) auth.getPrincipal();
        Utilisateur utilisateur = utilisateurService.findEntityById(principal.getId());
        upgradePasswordHash(utilisateur, request.motDePasse());

        if (utilisateur.isTotpActive()) {
            // Le mot de passe est correct mais la session n'est pas authentifiée tant que le
            // second facteur n'est pas validé ; le compteur d'échecs n'est pas remis à zéro.
            SecurityContextHolder.clearContext();
            securityContextRepository.saveContext(SecurityContextHolder.createEmptyContext(), httpRequest, httpResponse);
            httpRequest.getSession(true);
            httpRequest.changeSessionId();
            HttpSession session = httpRequest.getSession(false);
            session.setAttribute(PENDING_TOTP_ATTRIBUTE,
                    new PendingTotpLogin(utilisateur.getId(), email, Instant.now().plus(PENDING_TOTP_TTL)));
            return new LoginResult(null, true);
        }

        loginAttemptService.recordSuccess(email);
        saveSession(auth, httpRequest, httpResponse);
        return new LoginResult(toDto(utilisateur), false);
    }

    /**
     * Seconde étape de connexion : valide le code TOTP (ou un code de secours) et ouvre la session.
     *
     * @param code         code saisi
     * @param httpRequest  requête HTTP
     * @param httpResponse réponse HTTP
     * @return profil connecté
     * @throws CredentialsExpiredException si aucune étape intermédiaire valide n'existe
     * @throws BadCredentialsException     si le code est invalide
     */
    @Transactional
    public AuthUserResponseDto loginTotp(
            String code,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        HttpSession session = httpRequest.getSession(false);
        Object attribute = session == null ? null : session.getAttribute(PENDING_TOTP_ATTRIBUTE);
        if (!(attribute instanceof PendingTotpLogin pending) || Instant.now().isAfter(pending.expiresAt())) {
            if (session != null) {
                session.removeAttribute(PENDING_TOTP_ATTRIBUTE);
            }
            throw new CredentialsExpiredException("Étape de connexion expirée : saisissez à nouveau votre mot de passe.");
        }
        loginAttemptService.checkNotBlocked(pending.email());

        Utilisateur utilisateur = utilisateurService.findEntityById(pending.userId());
        if (!doubleAuthentificationService.verifierSecondFacteur(utilisateur, code)) {
            loginAttemptService.recordFailure(pending.email());
            throw new BadCredentialsException("Code de vérification invalide.");
        }
        utilisateurRepository.save(utilisateur);
        session.removeAttribute(PENDING_TOTP_ATTRIBUTE);
        loginAttemptService.recordSuccess(pending.email());

        saveSession(authentificationPour(utilisateur), httpRequest, httpResponse);
        return toDto(utilisateur);
    }

    /**
     * Recharge le compte en session après un changement de son état de sécurité (activation du
     * TOTP) : les droits du rôle remplacent l'accès limité à l'enrôlement.
     *
     * @param userId       compte connecté
     * @param httpRequest  requête HTTP
     * @param httpResponse réponse HTTP
     */
    @Transactional(readOnly = true)
    public void rafraichirSession(UUID userId, HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        saveSession(authentificationPour(utilisateurService.findEntityById(userId)), httpRequest, httpResponse);
    }

    private Authentication authentificationPour(Utilisateur utilisateur) {
        UserPrincipal principal = new UserPrincipal(utilisateur,
                politiqueDoubleAuthentification.enrolementRequis(utilisateur));
        return new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
    }

    /**
     * Crée un compte administrateur.
     * <p>
     * La création est réservée aux administrateurs déjà connectés (double authentification
     * configurée ; un jury ne peut pas créer de compte). Seule exception : lorsque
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
        if (utilisateurRepository.count() > 0 && !isAdmin(currentAuth)) {
            throw new AccessDeniedException(
                    "La création de compte est réservée aux administrateurs connectés.");
        }

        String email = request.email().trim().toLowerCase();
        String nom = request.nom() == null || request.nom().isBlank() ? null : request.nom().trim();
        passwordPolicy.validate(request.motDePasse(), email, nom);
        if (utilisateurRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Un compte utilise déjà cette adresse e-mail.");
        }
        Utilisateur saved = utilisateurRepository.save(
                new Utilisateur(email, passwordEncoder.encode(request.motDePasse()), nom));

        if (!callerAuthenticated) {
            // Compte initial : la session ouverte est limitée à l'enrôlement TOTP s'il est obligatoire.
            saveSession(authentificationPour(saved), httpRequest, httpResponse);
        }
        return toDto(saved);
    }

    private static boolean isAuthenticated(Authentication authentication) {
        return authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }

    private static boolean isAdmin(Authentication authentication) {
        return isAuthenticated(authentication) && authentication.getAuthorities().stream()
                .anyMatch(a -> RoleUtilisateur.ADMIN.autorite().equals(a.getAuthority()));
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
        return toDto(utilisateurService.findEntityById(principal.getId()));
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

    private AuthUserResponseDto toDto(Utilisateur user) {
        List<UUID> tournois = user.getTournoisAttribues().stream().sorted().toList();
        return new AuthUserResponseDto(user.getId(), user.getEmail(), user.getNom(), user.getSourceCatalogue(),
                user.isTotpActive(), user.getRole(), politiqueDoubleAuthentification.isObligatoire(), tournois);
    }

    /** Convertit une ancienne empreinte (BCrypt) en Argon2id après une vérification réussie. */
    private void upgradePasswordHash(Utilisateur utilisateur, String rawPassword) {
        if (passwordEncoder.upgradeEncoding(utilisateur.getMotDePasse())) {
            utilisateur.setMotDePasse(passwordEncoder.encode(rawPassword));
            utilisateurRepository.save(utilisateur);
        }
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
