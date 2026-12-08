package fr.cnd.auxclavierscitoyens.features.auth.controller;

import fr.cnd.auxclavierscitoyens.common.MessageResponseDto;
import fr.cnd.auxclavierscitoyens.config.OpenApiConfig;
import fr.cnd.auxclavierscitoyens.features.auth.dto.AuthUserResponseDto;
import fr.cnd.auxclavierscitoyens.features.auth.dto.LoginRequestDto;
import fr.cnd.auxclavierscitoyens.features.auth.dto.RegisterRequestDto;
import fr.cnd.auxclavierscitoyens.features.auth.dto.TotpChallengeResponseDto;
import fr.cnd.auxclavierscitoyens.features.auth.dto.TotpCodeRequestDto;
import fr.cnd.auxclavierscitoyens.features.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Contrôleur REST d'authentification par session.
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentification", description = "Connexion, inscription, déconnexion et profil courant")
public class AuthController {

    private final AuthService authService;

    /**
     * Initialise le contrôleur.
     *
     * @param authService service d'authentification
     */
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Connecte un utilisateur et crée le cookie de session. Si la double authentification est
     * active, répond HTTP 202 : le code TOTP doit être envoyé sur {@code /api/auth/login/totp}.
     *
     * @param request      identifiants
     * @param httpRequest  requête HTTP
     * @param httpResponse réponse HTTP
     * @return profil public connecté (200) ou demande de code TOTP (202)
     */
    @Operation(summary = "User login (step 1: password)")
    @PostMapping("/login")
    public ResponseEntity<Object> login(
            @Valid @RequestBody LoginRequestDto request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        AuthService.LoginResult result = authService.login(request, httpRequest, httpResponse);
        if (result.totpRequis()) {
            return ResponseEntity.status(HttpStatus.ACCEPTED).body(new TotpChallengeResponseDto(true,
                    "Saisissez le code à 6 chiffres de votre application d'authentification."));
        }
        return ResponseEntity.ok(result.utilisateur());
    }

    /**
     * Seconde étape de connexion : valide le code TOTP ou un code de secours.
     *
     * @param request      code saisi
     * @param httpRequest  requête HTTP
     * @param httpResponse réponse HTTP
     * @return profil public connecté
     */
    @Operation(summary = "User login (step 2: TOTP or recovery code)")
    @PostMapping("/login/totp")
    public AuthUserResponseDto loginTotp(
            @Valid @RequestBody TotpCodeRequestDto request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        return authService.loginTotp(request.code(), httpRequest, httpResponse);
    }

    /**
     * Crée un compte administrateur (réservé aux administrateurs connectés, sauf pour le
     * tout premier compte).
     *
     * @param request        données d'inscription
     * @param authentication session courante ({@code null} si anonyme)
     * @param httpRequest  requête HTTP
     * @param httpResponse réponse HTTP
     * @return profil créé (HTTP 201)
     */
    @Operation(summary = "Register a new user")
    @PostMapping("/register")
    public ResponseEntity<AuthUserResponseDto> register(
            @Valid @RequestBody RegisterRequestDto request,
            Authentication authentication,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authService.register(request, authentication, httpRequest, httpResponse));
    }

    /**
     * Retourne le profil de l'utilisateur connecté.
     *
     * @param authentication session courante
     * @return profil public
     */
    @Operation(summary = "Get the current authenticated user",
            security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @GetMapping("/me")
    public AuthUserResponseDto me(Authentication authentication) {
        return authService.getCurrentUser(authentication);
    }

    /**
     * Déconnecte l'utilisateur courant.
     *
     * @param httpRequest  requête HTTP
     * @param httpResponse réponse HTTP
     * @return message de confirmation
     */
    @Operation(summary = "Logout current user")
    @PostMapping("/logout")
    public MessageResponseDto logout(HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        return authService.logout(httpRequest, httpResponse);
    }
}
