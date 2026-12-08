package fr.cnd.auxclavierscitoyens.features.auth.controller;

import fr.cnd.auxclavierscitoyens.common.MessageResponseDto;
import fr.cnd.auxclavierscitoyens.config.OpenApiConfig;
import fr.cnd.auxclavierscitoyens.features.auth.dto.TotpCodeRequestDto;
import fr.cnd.auxclavierscitoyens.features.auth.dto.TotpCodesSecoursResponseDto;
import fr.cnd.auxclavierscitoyens.features.auth.dto.TotpDesactivationRequestDto;
import fr.cnd.auxclavierscitoyens.features.auth.dto.TotpInitialisationRequestDto;
import fr.cnd.auxclavierscitoyens.features.auth.dto.TotpInitialisationResponseDto;
import fr.cnd.auxclavierscitoyens.features.auth.model.UserPrincipal;
import fr.cnd.auxclavierscitoyens.features.auth.service.AuthService;
import fr.cnd.auxclavierscitoyens.features.auth.service.DoubleAuthentificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Gestion de la double authentification TOTP du compte connecté.
 */
@RestController
@RequestMapping("/api/auth/totp")
@Tag(name = "Double authentification", description = "Activation et gestion du TOTP (RFC 6238)")
@SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME)
public class TotpController {

    private final DoubleAuthentificationService doubleAuthentificationService;
    private final AuthService authService;

    /**
     * Initialise le contrôleur.
     *
     * @param doubleAuthentificationService service de double authentification
     * @param authService                   service d'authentification (mise à jour de la session)
     */
    public TotpController(DoubleAuthentificationService doubleAuthentificationService, AuthService authService) {
        this.doubleAuthentificationService = doubleAuthentificationService;
        this.authService = authService;
    }

    /**
     * Démarre l'enrôlement (confirmation par mot de passe).
     *
     * @param principal utilisateur connecté
     * @param request   mot de passe actuel
     * @return secret, URI {@code otpauth://} et QR code
     */
    @Operation(summary = "Start TOTP enrollment")
    @PostMapping("/initialisation")
    public TotpInitialisationResponseDto initialiser(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody TotpInitialisationRequestDto request) {
        return doubleAuthentificationService.initialiser(principal.getId(), request.motDePasse());
    }

    /**
     * Active la double authentification avec un premier code. La session reçoit ensuite les
     * droits du rôle du compte (elle était limitée à l'enrôlement si le TOTP est obligatoire).
     *
     * @param principal    utilisateur connecté
     * @param request      code TOTP
     * @param httpRequest  requête HTTP
     * @param httpResponse réponse HTTP
     * @return codes de secours (affichés une seule fois)
     */
    @Operation(summary = "Confirm and enable TOTP")
    @PostMapping("/activation")
    public TotpCodesSecoursResponseDto activer(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody TotpCodeRequestDto request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        TotpCodesSecoursResponseDto codes = doubleAuthentificationService.activer(principal.getId(), request.code());
        authService.rafraichirSession(principal.getId(), httpRequest, httpResponse);
        return codes;
    }

    /**
     * Désactive la double authentification.
     *
     * @param principal utilisateur connecté
     * @param request   mot de passe et code de vérification
     * @return confirmation
     */
    @Operation(summary = "Disable TOTP")
    @PostMapping("/desactivation")
    public MessageResponseDto desactiver(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody TotpDesactivationRequestDto request) {
        doubleAuthentificationService.desactiver(principal.getId(), request.motDePasse(), request.code());
        return new MessageResponseDto("Double authentification désactivée.");
    }

    /**
     * Génère de nouveaux codes de secours.
     *
     * @param principal utilisateur connecté
     * @param request   code TOTP courant
     * @return nouveaux codes de secours
     */
    @Operation(summary = "Regenerate TOTP recovery codes")
    @PostMapping("/codes-secours")
    public TotpCodesSecoursResponseDto regenererCodesSecours(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody TotpCodeRequestDto request) {
        return doubleAuthentificationService.regenererCodesSecours(principal.getId(), request.code());
    }
}
