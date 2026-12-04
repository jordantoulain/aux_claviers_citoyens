package fr.cnd.auxclavierscitoyens.features.round.controller;

import fr.cnd.auxclavierscitoyens.config.OpenApiConfig;
import fr.cnd.auxclavierscitoyens.features.round.dto.CreateRoundItemRequestDto;
import fr.cnd.auxclavierscitoyens.features.round.dto.RoundDetailResponseDto;
import fr.cnd.auxclavierscitoyens.features.round.dto.RoundSummaryResponseDto;
import fr.cnd.auxclavierscitoyens.features.round.service.RoundService;
import fr.cnd.auxclavierscitoyens.features.tournoi.dto.TournoiDetailResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Contrôleur REST de gestion des rounds d'un tournoi.
 */
@RestController
@RequestMapping("/api/tournois/{tournoiId}/rounds")
@Tag(name = "Rounds", description = "Gestion des tours de jeu d'un tournoi")
public class RoundController {

    private final RoundService roundService;

    /**
     * Initialise le contrôleur.
     *
     * @param roundService service des rounds
     */
    public RoundController(RoundService roundService) {
        this.roundService = roundService;
    }

    /**
     * Liste les rounds d'un tournoi.
     *
     * @param tournoiId identifiant du tournoi
     * @return liste des rounds
     */
    @Operation(summary = "List rounds for a tournament")
    @GetMapping
    public List<RoundSummaryResponseDto> listRounds(@PathVariable UUID tournoiId) {
        return roundService.listRoundsForTournament(tournoiId);
    }

    /**
     * Retourne les détails d'un round dans un tournoi.
     *
     * @param tournoiId identifiant du tournoi
     * @param roundId   identifiant du round
     * @return détails du round
     */
    @Operation(summary = "Get a round in a tournament")
    @GetMapping("/{roundId}")
    public RoundDetailResponseDto getRound(@PathVariable UUID tournoiId, @PathVariable UUID roundId) {
        return roundService.getRoundInTournament(tournoiId, roundId);
    }

    /**
     * Crée un ensemble de rounds dans un tournoi.
     *
     * @param tournoiId identifiant du tournoi
     * @param rounds    tableau des rounds à créer
     * @return tournoi mis à jour (HTTP 201)
     */
    @Operation(summary = "Create rounds in a tournament",
            security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @PostMapping
    public ResponseEntity<TournoiDetailResponseDto> createRounds(
            @PathVariable UUID tournoiId,
            @RequestBody @Size(max = 128, message = "128 rounds maximum par lot.") List<@Valid CreateRoundItemRequestDto> rounds) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(roundService.createRoundsInTournament(tournoiId, rounds));
    }

    /**
     * Supprime un round d'un tournoi.
     *
     * @param tournoiId identifiant du tournoi
     * @param roundId   identifiant du round
     * @return tournoi mis à jour
     */
    @Operation(summary = "Delete a round in a tournament",
            security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @DeleteMapping("/{roundId}")
    public TournoiDetailResponseDto deleteRound(@PathVariable UUID tournoiId, @PathVariable UUID roundId) {
        return roundService.deleteRoundInTournament(tournoiId, roundId);
    }
}
