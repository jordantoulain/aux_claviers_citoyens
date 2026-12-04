package fr.cnd.auxclavierscitoyens.features.tournoi.controller;

import fr.cnd.auxclavierscitoyens.common.MessageResponseDto;
import fr.cnd.auxclavierscitoyens.config.OpenApiConfig;
import fr.cnd.auxclavierscitoyens.features.equipe.dto.EquipeResponseDto;
import fr.cnd.auxclavierscitoyens.features.tournoi.dto.CreateTournoiRequestDto;
import fr.cnd.auxclavierscitoyens.features.tournoi.dto.TournoiDetailResponseDto;
import fr.cnd.auxclavierscitoyens.features.tournoi.dto.TournoiSummaryResponseDto;
import fr.cnd.auxclavierscitoyens.features.tournoi.dto.UpdateTournoiRequestDto;
import fr.cnd.auxclavierscitoyens.features.tournoi.service.TournoiService;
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
 * Contrôleur REST de gestion des tournois e-sport.
 */
@RestController
@RequestMapping("/api/tournois")
@Tag(name = "Tournois", description = "Gestion et consultation des tournois et classements")
public class TournoiController {

    private final TournoiService tournoiService;

    /**
     * Initialise le contrôleur.
     *
     * @param tournoiService service des tournois
     */
    public TournoiController(TournoiService tournoiService) {
        this.tournoiService = tournoiService;
    }

    /**
     * Liste les tournois avec filtres optionnels.
     *
     * @param jeuId  filtre par jeu
     * @param statut filtre par statut
     * @param search recherche textuelle
     * @return liste des tournois
     */
    @Operation(summary = "List tournaments")
    @GetMapping
    public List<TournoiSummaryResponseDto> listTournaments(
            @RequestParam(required = false) UUID jeuId,
            @RequestParam(required = false) Boolean statut,
            @RequestParam(required = false) String search) {
        return tournoiService.listTournaments(jeuId, statut, search);
    }

    /**
     * Crée un tournoi.
     *
     * @param request données du tournoi
     * @return tournoi créé (HTTP 201)
     */
    @Operation(summary = "Create a tournament",
            security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @PostMapping
    public ResponseEntity<TournoiDetailResponseDto> createTournament(@Valid @RequestBody CreateTournoiRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tournoiService.createTournament(request));
    }

    /**
     * Affiche les détails d'un tournoi.
     *
     * @param tournoiId identifiant UUID
     * @return détails du tournoi
     */
    @Operation(summary = "Get a tournament")
    @GetMapping("/{tournoiId}")
    public TournoiDetailResponseDto getTournament(@PathVariable UUID tournoiId) {
        return tournoiService.getTournament(tournoiId);
    }

    /**
     * Met à jour un tournoi.
     *
     * @param tournoiId identifiant UUID
     * @param request   champs à modifier
     * @return tournoi mis à jour
     */
    @Operation(summary = "Update a tournament",
            security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @PutMapping("/{tournoiId}")
    public TournoiDetailResponseDto updateTournament(
            @PathVariable UUID tournoiId,
            @Valid @RequestBody UpdateTournoiRequestDto request) {
        return tournoiService.updateTournament(tournoiId, request);
    }

    /**
     * Supprime définitivement un tournoi.
     *
     * @param tournoiId identifiant UUID
     * @return message de confirmation
     */
    @Operation(summary = "Delete a tournament",
            security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @DeleteMapping("/{tournoiId}")
    public MessageResponseDto deleteTournament(@PathVariable UUID tournoiId) {
        return tournoiService.deleteTournament(tournoiId);
    }

    /**
     * Retourne le classement des équipes du tournoi.
     *
     * @param tournoiId identifiant UUID
     * @return équipes classées par points décroissants
     */
    @Operation(summary = "Get tournament ranking")
    @GetMapping("/{tournoiId}/classement")
    public List<EquipeResponseDto> getClassement(@PathVariable UUID tournoiId) {
        return tournoiService.getClassement(tournoiId);
    }
}
