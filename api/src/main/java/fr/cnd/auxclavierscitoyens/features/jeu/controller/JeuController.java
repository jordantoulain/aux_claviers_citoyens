package fr.cnd.auxclavierscitoyens.features.jeu.controller;

import fr.cnd.auxclavierscitoyens.common.MessageResponseDto;
import fr.cnd.auxclavierscitoyens.config.OpenApiConfig;
import fr.cnd.auxclavierscitoyens.features.jeu.dto.*;
import fr.cnd.auxclavierscitoyens.features.jeu.service.JeuService;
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
 * Contrôleur REST exposant les opérations sur les jeux et leurs barèmes.
 */
@RestController
@RequestMapping("/api/jeux")
@Tag(name = "Jeux", description = "Gestion des jeux et de leurs barèmes de points")
public class JeuController {

    private final JeuService jeuService;

    /**
     * Initialise le contrôleur des jeux.
     *
     * @param jeuService service métier des jeux
     */
    public JeuController(JeuService jeuService) {
        this.jeuService = jeuService;
    }

    /**
     * Liste l'ensemble des jeux disponibles.
     *
     * @return liste des jeux
     */
    @Operation(summary = "List games")
    @GetMapping
    public List<JeuResponseDto> listGames() {
        return jeuService.listGames();
    }

    /**
     * Ajoute un jeu au système.
     *
     * @param request données du jeu
     * @return jeu créé (HTTP 201)
     */
    @Operation(summary = "Create a game", security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @PostMapping
    public ResponseEntity<JeuResponseDto> createGame(@Valid @RequestBody CreateJeuRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(jeuService.createGame(request));
    }

    /**
     * Affiche les détails d'un jeu.
     *
     * @param jeuId identifiant UUID du jeu
     * @return détails du jeu
     */
    @Operation(summary = "Get a game")
    @GetMapping("/{jeuId}")
    public JeuResponseDto getGame(@PathVariable UUID jeuId) {
        return jeuService.getGame(jeuId);
    }

    /**
     * Met à jour un jeu existant.
     *
     * @param jeuId   identifiant UUID du jeu
     * @param request champs à mettre à jour
     * @return jeu mis à jour
     */
    @Operation(summary = "Update a game", security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @PutMapping("/{jeuId}")
    public JeuResponseDto updateGame(@PathVariable UUID jeuId, @Valid @RequestBody UpdateJeuRequestDto request) {
        return jeuService.updateGame(jeuId, request);
    }

    /**
     * Supprime définitivement un jeu.
     *
     * @param jeuId identifiant UUID du jeu
     * @return message de confirmation
     */
    @Operation(summary = "Delete a game", security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @DeleteMapping("/{jeuId}")
    public MessageResponseDto deleteGame(@PathVariable UUID jeuId) {
        return jeuService.deleteGame(jeuId);
    }

    /**
     * Liste les barèmes configurés pour un jeu.
     *
     * @param jeuId identifiant UUID du jeu
     * @return barèmes du jeu
     */
    @Operation(summary = "List baremes for a game")
    @GetMapping("/{jeuId}/baremes")
    public List<BaremeResponseDto> listBaremes(@PathVariable UUID jeuId) {
        return jeuService.listBaremesForGame(jeuId);
    }

    /**
     * Définit ou met à jour les points associés à un évènement pour ce jeu.
     *
     * @param jeuId       identifiant UUID du jeu
     * @param evenementId identifiant UUID de l'évènement
     * @param request     nombre de points
     * @return barème enregistré
     */
    @Operation(summary = "Upsert bareme for a game", security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @PutMapping("/{jeuId}/baremes/{evenementId}")
    public BaremeResponseDto upsertBareme(
            @PathVariable UUID jeuId,
            @PathVariable UUID evenementId,
            @Valid @RequestBody UpsertBaremeRequestDto request) {
        return jeuService.upsertBareme(jeuId, evenementId, request);
    }

    /**
     * Retire un évènement du barème d'un jeu.
     *
     * @param jeuId       identifiant UUID du jeu
     * @param evenementId identifiant UUID de l'évènement
     * @return message de confirmation
     */
    @Operation(summary = "Delete bareme from a game", security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @DeleteMapping("/{jeuId}/baremes/{evenementId}")
    public MessageResponseDto deleteBareme(@PathVariable UUID jeuId, @PathVariable UUID evenementId) {
        return jeuService.deleteBareme(jeuId, evenementId);
    }
}
