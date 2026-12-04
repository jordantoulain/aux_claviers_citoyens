package fr.cnd.auxclavierscitoyens.features.match.controller;

import fr.cnd.auxclavierscitoyens.common.MessageResponseDto;
import fr.cnd.auxclavierscitoyens.config.OpenApiConfig;
import fr.cnd.auxclavierscitoyens.features.match.dto.CreateMatchRequestDto;
import fr.cnd.auxclavierscitoyens.features.match.dto.MatchResponseDto;
import fr.cnd.auxclavierscitoyens.features.match.dto.UpdateMatchScoreRequestDto;
import fr.cnd.auxclavierscitoyens.features.match.service.MatchService;
import fr.cnd.auxclavierscitoyens.features.round.dto.RoundDetailResponseDto;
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
 * Contrôleur REST de gestion des matchs et des scores par équipe.
 */
@RestController
@RequestMapping("/api")
@Tag(name = "Matchs", description = "Gestion des matchs, des participations et des scores")
public class MatchController {

    private final MatchService matchService;

    /**
     * Initialise le contrôleur.
     *
     * @param matchService service des matchs
     */
    public MatchController(MatchService matchService) {
        this.matchService = matchService;
    }

    /**
     * Liste tous les matchs d'un tournoi.
     *
     * @param tournoiId identifiant du tournoi
     * @return liste des matchs
     */
    @Operation(summary = "List matches for a tournament")
    @GetMapping("/tournois/{tournoiId}/matches")
    public List<MatchResponseDto> listMatches(@PathVariable UUID tournoiId) {
        return matchService.listMatchesForTournament(tournoiId);
    }

    /**
     * Retourne les détails d'un match dans un tournoi.
     *
     * @param tournoiId identifiant du tournoi
     * @param matchId   identifiant du match
     * @return détails du match
     */
    @Operation(summary = "Get a match in a tournament")
    @GetMapping("/tournois/{tournoiId}/matches/{matchId}")
    public MatchResponseDto getMatch(@PathVariable UUID tournoiId, @PathVariable UUID matchId) {
        return matchService.getMatchInTournament(tournoiId, matchId);
    }

    /**
     * Crée un match dans un round.
     *
     * @param roundId identifiant du round
     * @param request données du match
     * @return round mis à jour (HTTP 201)
     */
    @Operation(summary = "Create a match in a round",
            security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @PostMapping("/rounds/{roundId}/matches")
    public ResponseEntity<RoundDetailResponseDto> createMatch(
            @PathVariable UUID roundId,
            @Valid @RequestBody CreateMatchRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(matchService.createMatchInRound(roundId, request));
    }

    /**
     * Crée un ensemble de matchs dans un round.
     *
     * @param roundId identifiant du round
     * @param matches tableau des matchs à créer
     * @return round mis à jour (HTTP 201)
     */
    @Operation(summary = "Create matches in a round",
            security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @PostMapping("/rounds/{roundId}/matches/batch")
    public ResponseEntity<RoundDetailResponseDto> createMatches(
            @PathVariable UUID roundId,
            @RequestBody @Size(max = 128, message = "128 matchs maximum par lot.") List<@Valid CreateMatchRequestDto> matches) {
        return ResponseEntity.status(HttpStatus.CREATED).body(matchService.createMatchesInRound(roundId, matches));
    }

    /**
     * Supprime un match d'un round.
     *
     * @param roundId identifiant du round
     * @param matchId identifiant du match
     * @return round mis à jour
     */
    @Operation(summary = "Delete a match in a round",
            security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @DeleteMapping("/rounds/{roundId}/matches/{matchId}")
    public RoundDetailResponseDto deleteMatch(@PathVariable UUID roundId, @PathVariable UUID matchId) {
        return matchService.deleteMatchInRound(roundId, matchId);
    }

    /**
     * Met à jour le score d'une équipe dans un match d'un tournoi.
     *
     * @param tournoiId identifiant du tournoi
     * @param matchId   identifiant du match
     * @param request   identifiant de l'équipe et nouveau score
     * @return message confirmant la mise à jour
     */
    @Operation(summary = "Update match points",
            security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @PatchMapping("/tournois/{tournoiId}/matches/{matchId}/score")
    public MessageResponseDto updateMatchPoints(
            @PathVariable UUID tournoiId,
            @PathVariable UUID matchId,
            @Valid @RequestBody UpdateMatchScoreRequestDto request) {
        return matchService.updateMatchPoints(tournoiId, matchId, request);
    }
}
