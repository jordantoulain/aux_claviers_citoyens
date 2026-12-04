package fr.cnd.auxclavierscitoyens.features.joueur.controller;

import fr.cnd.auxclavierscitoyens.common.MessageResponseDto;
import fr.cnd.auxclavierscitoyens.config.OpenApiConfig;
import fr.cnd.auxclavierscitoyens.features.joueur.dto.CreateJoueurRequestDto;
import fr.cnd.auxclavierscitoyens.features.joueur.dto.JoueurResponseDto;
import fr.cnd.auxclavierscitoyens.features.joueur.dto.UpdateJoueurRequestDto;
import fr.cnd.auxclavierscitoyens.features.joueur.service.JoueurService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Contrôleur REST de gestion des joueurs.
 */
@RestController
@RequestMapping("/api/joueurs")
@Tag(name = "Joueurs", description = "Gestion des joueurs enregistrés dans le système")
public class JoueurController {

    private final JoueurService joueurService;

    /**
     * Initialise le contrôleur.
     *
     * @param joueurService service des joueurs
     */
    public JoueurController(JoueurService joueurService) {
        this.joueurService = joueurService;
    }

    /**
     * Liste tous les joueurs.
     *
     * @return liste des joueurs
     */
    @Operation(summary = "List players")
    @GetMapping
    public List<JoueurResponseDto> listPlayers() {
        return joueurService.listPlayers();
    }

    /**
     * Crée un joueur.
     *
     * @param request données du joueur
     * @return joueur créé (HTTP 201)
     */
    @Operation(summary = "Create a player", security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @PostMapping
    public ResponseEntity<JoueurResponseDto> createPlayer(@Valid @RequestBody CreateJoueurRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(joueurService.createPlayer(request));
    }

    /**
     * Retourne un joueur par ID.
     *
     * @param joueurId identifiant UUID
     * @return détails du joueur
     */
    @Operation(summary = "Get a player")
    @GetMapping("/{joueurId}")
    public JoueurResponseDto getPlayer(@PathVariable UUID joueurId) {
        return joueurService.getPlayer(joueurId);
    }

    /**
     * Met à jour un joueur.
     *
     * @param joueurId identifiant UUID
     * @param request  champs à modifier
     * @return joueur mis à jour
     */
    @Operation(summary = "Update a player", security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @PutMapping("/{joueurId}")
    public JoueurResponseDto updatePlayer(
            @PathVariable UUID joueurId,
            @Valid @RequestBody UpdateJoueurRequestDto request) {
        return joueurService.updatePlayer(joueurId, request);
    }

    /**
     * Supprime définitivement un joueur.
     *
     * @param joueurId identifiant UUID
     * @return message de confirmation
     */
    @Operation(summary = "Delete a player", security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @DeleteMapping("/{joueurId}")
    public MessageResponseDto deletePlayer(@PathVariable UUID joueurId) {
        return joueurService.deletePlayer(joueurId);
    }
}
