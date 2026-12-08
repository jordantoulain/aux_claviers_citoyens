package fr.cnd.auxclavierscitoyens.features.equipe.controller;

import fr.cnd.auxclavierscitoyens.common.MessageResponseDto;
import fr.cnd.auxclavierscitoyens.config.OpenApiConfig;
import fr.cnd.auxclavierscitoyens.features.equipe.dto.CreateEquipeRequestDto;
import fr.cnd.auxclavierscitoyens.features.equipe.dto.EquipeResponseDto;
import fr.cnd.auxclavierscitoyens.features.equipe.dto.UpdateEquipeRequestDto;
import fr.cnd.auxclavierscitoyens.features.auth.model.UserPrincipal;
import fr.cnd.auxclavierscitoyens.features.equipe.service.EquipeService;
import fr.cnd.auxclavierscitoyens.features.jury.service.JuryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Contrôleur REST de gestion des équipes d'un tournoi et de leurs joueurs.
 * <p>
 * Les équipes et leurs joueurs sont gérés par les administrateurs et par les jurys des seuls
 * tournois qui leur sont attribués ; l'attribution de points reste réservée aux administrateurs.
 */
@RestController
@RequestMapping("/api/tournois/{tournoiId}/equipes")
@Tag(name = "Équipes", description = "Gestion des équipes inscrites dans un tournoi")
public class EquipeController {

    private final EquipeService equipeService;
    private final JuryService juryService;

    /**
     * Initialise le contrôleur.
     *
     * @param equipeService service des équipes
     * @param juryService   contrôle d'accès des jurys à leurs tournois
     */
    public EquipeController(EquipeService equipeService, JuryService juryService) {
        this.equipeService = equipeService;
        this.juryService = juryService;
    }

    /**
     * Liste les équipes d'un tournoi.
     *
     * @param tournoiId identifiant du tournoi
     * @return liste des équipes
     */
    @Operation(summary = "List teams for a tournament")
    @GetMapping
    public List<EquipeResponseDto> listTeams(@PathVariable UUID tournoiId) {
        return equipeService.listTeamsForTournament(tournoiId);
    }

    /**
     * Inscrit une équipe dans un tournoi.
     *
     * @param tournoiId identifiant du tournoi
     * @param principal compte connecté (administrateur ou jury du tournoi)
     * @param request   données de l'équipe
     * @return équipe créée (HTTP 201)
     */
    @Operation(summary = "Create a team in a tournament",
            security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @PostMapping
    public ResponseEntity<EquipeResponseDto> createTeam(
            @PathVariable UUID tournoiId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateEquipeRequestDto request) {
        juryService.verifierGestionTournoi(principal, tournoiId);
        return ResponseEntity.status(HttpStatus.CREATED).body(equipeService.createTeam(tournoiId, request));
    }

    /**
     * Affiche une équipe d'un tournoi.
     *
     * @param tournoiId identifiant du tournoi
     * @param equipeId  identifiant de l'équipe
     * @return détails de l'équipe
     */
    @Operation(summary = "Find a team")
    @GetMapping("/{equipeId}")
    public EquipeResponseDto findTeam(@PathVariable UUID tournoiId, @PathVariable UUID equipeId) {
        return equipeService.findTeam(tournoiId, equipeId);
    }

    /**
     * Modifie une équipe d'un tournoi.
     *
     * @param tournoiId identifiant du tournoi
     * @param principal compte connecté (administrateur ou jury du tournoi)
     * @param equipeId  identifiant de l'équipe
     * @param request   champs à modifier
     * @return équipe mise à jour
     */
    @Operation(summary = "Update a team in a tournament",
            security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @PutMapping("/{equipeId}")
    public EquipeResponseDto updateTeam(
            @PathVariable UUID tournoiId,
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID equipeId,
            @Valid @RequestBody UpdateEquipeRequestDto request) {
        juryService.verifierGestionTournoi(principal, tournoiId);
        if (request.points() != null) {
            juryService.exigerAdministrateur(principal, "Seul un administrateur peut modifier les points d'une équipe.");
        }
        return equipeService.updateTeam(tournoiId, equipeId, request);
    }

    /**
     * Retire une équipe d'un tournoi.
     *
     * @param tournoiId identifiant du tournoi
     * @param principal compte connecté (administrateur ou jury du tournoi)
     * @param equipeId  identifiant de l'équipe
     * @return message de confirmation
     */
    @Operation(summary = "Remove a team from a tournament",
            security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @DeleteMapping("/{equipeId}")
    public MessageResponseDto removeTeam(
            @PathVariable UUID tournoiId,
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID equipeId) {
        juryService.verifierGestionTournoi(principal, tournoiId);
        return equipeService.removeTeam(tournoiId, equipeId);
    }

    /**
     * Ajoute un joueur à une équipe.
     *
     * @param tournoiId identifiant du tournoi
     * @param principal compte connecté (administrateur ou jury du tournoi)
     * @param equipeId  identifiant de l'équipe
     * @param joueurId  identifiant du joueur
     * @return équipe mise à jour
     */
    @Operation(summary = "Add a player to a team",
            security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @PostMapping("/{equipeId}/joueurs/{joueurId}")
    public EquipeResponseDto addPlayer(
            @PathVariable UUID tournoiId,
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID equipeId,
            @PathVariable UUID joueurId) {
        juryService.verifierGestionTournoi(principal, tournoiId);
        return equipeService.addPlayerToTeam(tournoiId, equipeId, joueurId);
    }

    /**
     * Retire un joueur d'une équipe.
     *
     * @param tournoiId identifiant du tournoi
     * @param principal compte connecté (administrateur ou jury du tournoi)
     * @param equipeId  identifiant de l'équipe
     * @param joueurId  identifiant du joueur
     * @return équipe mise à jour
     */
    @Operation(summary = "Remove a player from a team",
            security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @DeleteMapping("/{equipeId}/joueurs/{joueurId}")
    public EquipeResponseDto removePlayer(
            @PathVariable UUID tournoiId,
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID equipeId,
            @PathVariable UUID joueurId) {
        juryService.verifierGestionTournoi(principal, tournoiId);
        return equipeService.removePlayerFromTeam(tournoiId, equipeId, joueurId);
    }

    /**
     * Applique un évènement du barème du jeu aux points de classement d'une équipe.
     *
     * @param tournoiId   identifiant du tournoi
     * @param equipeId    identifiant de l'équipe
     * @param evenementId identifiant de l'évènement
     * @return équipe mise à jour
     */
    @Operation(summary = "Award tournament ranking points from game scoring rule",
            security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @PostMapping("/{equipeId}/evenements/{evenementId}")
    public EquipeResponseDto awardEventPoints(
            @PathVariable UUID tournoiId,
            @PathVariable UUID equipeId,
            @PathVariable UUID evenementId) {
        return equipeService.awardEventPoints(tournoiId, equipeId, evenementId);
    }
}
