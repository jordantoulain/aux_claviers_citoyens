package fr.cnd.auxclavierscitoyens.features.utilisateur.controller;

import fr.cnd.auxclavierscitoyens.common.MessageResponseDto;
import fr.cnd.auxclavierscitoyens.config.OpenApiConfig;
import fr.cnd.auxclavierscitoyens.features.auth.model.UserPrincipal;
import fr.cnd.auxclavierscitoyens.features.utilisateur.dto.UpdatePasswordRequestDto;
import fr.cnd.auxclavierscitoyens.features.utilisateur.dto.UpdateUtilisateurRequestDto;
import fr.cnd.auxclavierscitoyens.features.utilisateur.dto.UtilisateurResponseDto;
import fr.cnd.auxclavierscitoyens.features.utilisateur.service.UtilisateurService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Contrôleur REST de gestion des utilisateurs authentifiés.
 */
@RestController
@RequestMapping("/api/utilisateurs")
@Tag(name = "Utilisateurs", description = "Consultation et modification des comptes utilisateurs")
@SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME)
public class UtilisateurController {

    private final UtilisateurService utilisateurService;

    /**
     * Initialise le contrôleur.
     *
     * @param utilisateurService service utilisateur
     */
    public UtilisateurController(UtilisateurService utilisateurService) {
        this.utilisateurService = utilisateurService;
    }

    /**
     * Récupère les informations de son propre compte (403 pour un autre compte).
     *
     * @param userId    identifiant UUID
     * @param principal utilisateur connecté
     * @return informations publiques
     */
    @Operation(summary = "Get a user by id (own account only)")
    @GetMapping("/{userId}")
    public UtilisateurResponseDto getUserById(
            @PathVariable UUID userId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return utilisateurService.getById(userId, requesterId(principal));
    }

    /**
     * Met à jour les informations personnelles de son propre compte (403 pour un autre compte).
     *
     * @param userId    identifiant UUID
     * @param principal utilisateur connecté
     * @param request   champs à modifier
     * @return informations mises à jour
     */
    @Operation(summary = "Update user details (own account only)")
    @PutMapping("/{userId}")
    public UtilisateurResponseDto updateUserDetails(
            @PathVariable UUID userId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateUtilisateurRequestDto request) {
        return utilisateurService.updateDetails(userId, requesterId(principal), request);
    }

    /**
     * Modifie le mot de passe de son propre compte, après vérification du mot de passe actuel.
     *
     * @param userId    identifiant UUID
     * @param principal utilisateur connecté
     * @param request   mot de passe actuel et nouveau mot de passe
     * @return message de confirmation
     */
    @Operation(summary = "Update user password (own account only)")
    @PatchMapping("/{userId}/password")
    public MessageResponseDto updateUserPassword(
            @PathVariable UUID userId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdatePasswordRequestDto request) {
        return utilisateurService.updatePassword(userId, requesterId(principal), request);
    }

    private static UUID requesterId(UserPrincipal principal) {
        return principal == null ? null : principal.getId();
    }
}
