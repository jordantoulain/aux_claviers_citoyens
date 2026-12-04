package fr.cnd.auxclavierscitoyens.features.utilisateur.controller;

import fr.cnd.auxclavierscitoyens.common.MessageResponseDto;
import fr.cnd.auxclavierscitoyens.config.OpenApiConfig;
import fr.cnd.auxclavierscitoyens.features.utilisateur.dto.UpdatePasswordRequestDto;
import fr.cnd.auxclavierscitoyens.features.utilisateur.dto.UpdateUtilisateurRequestDto;
import fr.cnd.auxclavierscitoyens.features.utilisateur.dto.UtilisateurResponseDto;
import fr.cnd.auxclavierscitoyens.features.utilisateur.service.UtilisateurService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
     * Récupère les informations publiques d'un utilisateur par ID.
     *
     * @param userId identifiant UUID
     * @return informations publiques
     */
    @Operation(summary = "Get a user by id")
    @GetMapping("/{userId}")
    public UtilisateurResponseDto getUserById(@PathVariable UUID userId) {
        return utilisateurService.getById(userId);
    }

    /**
     * Met à jour les informations personnelles d'un utilisateur.
     *
     * @param userId  identifiant UUID
     * @param request champs à modifier
     * @return informations mises à jour
     */
    @Operation(summary = "Update user details")
    @PutMapping("/{userId}")
    public UtilisateurResponseDto updateUserDetails(
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateUtilisateurRequestDto request) {
        return utilisateurService.updateDetails(userId, request);
    }

    /**
     * Modifie le mot de passe d'un utilisateur.
     *
     * @param userId  identifiant UUID
     * @param request nouveau mot de passe
     * @return message de confirmation
     */
    @Operation(summary = "Update user password")
    @PatchMapping("/{userId}/password")
    public MessageResponseDto updateUserPassword(
            @PathVariable UUID userId,
            @Valid @RequestBody UpdatePasswordRequestDto request) {
        return utilisateurService.updatePassword(userId, request);
    }
}
