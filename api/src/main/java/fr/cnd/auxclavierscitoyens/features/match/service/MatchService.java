package fr.cnd.auxclavierscitoyens.features.match.service;

import fr.cnd.auxclavierscitoyens.common.BusinessRuleException;
import fr.cnd.auxclavierscitoyens.common.DuplicateResourceException;
import fr.cnd.auxclavierscitoyens.common.MessageResponseDto;
import fr.cnd.auxclavierscitoyens.common.ResourceNotFoundException;
import fr.cnd.auxclavierscitoyens.features.equipe.model.Equipe;
import fr.cnd.auxclavierscitoyens.features.equipe.repository.EquipeRepository;
import fr.cnd.auxclavierscitoyens.features.match.dto.CreateMatchRequestDto;
import fr.cnd.auxclavierscitoyens.features.match.dto.MatchResponseDto;
import fr.cnd.auxclavierscitoyens.features.match.dto.ParticipationResponseDto;
import fr.cnd.auxclavierscitoyens.features.match.dto.UpdateMatchScoreRequestDto;
import fr.cnd.auxclavierscitoyens.features.match.model.Match;
import fr.cnd.auxclavierscitoyens.features.match.model.Participation;
import fr.cnd.auxclavierscitoyens.features.match.repository.MatchRepository;
import fr.cnd.auxclavierscitoyens.features.match.repository.ParticipationRepository;
import fr.cnd.auxclavierscitoyens.features.round.dto.RoundDetailResponseDto;
import fr.cnd.auxclavierscitoyens.features.round.model.Round;
import fr.cnd.auxclavierscitoyens.features.round.repository.RoundRepository;
import fr.cnd.auxclavierscitoyens.features.round.service.RoundService;
import fr.cnd.auxclavierscitoyens.features.tournoi.repository.TournoiRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Service métier de gestion des matchs et des scores de participation.
 */
@Service
public class MatchService {

    private final MatchRepository matchRepository;
    private final ParticipationRepository participationRepository;
    private final RoundRepository roundRepository;
    private final EquipeRepository equipeRepository;
    private final TournoiRepository tournoiRepository;
    private final RoundService roundService;

    /**
     * Initialise le service des matchs.
     *
     * @param matchRepository         dépôt JPA match
     * @param participationRepository dépôt JPA participation
     * @param roundRepository         dépôt JPA round
     * @param equipeRepository        dépôt JPA équipe
     * @param tournoiRepository       dépôt JPA tournoi
     * @param roundService            service round
     */
    public MatchService(
            MatchRepository matchRepository,
            ParticipationRepository participationRepository,
            RoundRepository roundRepository,
            EquipeRepository equipeRepository,
            TournoiRepository tournoiRepository,
            RoundService roundService) {
        this.matchRepository = matchRepository;
        this.participationRepository = participationRepository;
        this.roundRepository = roundRepository;
        this.equipeRepository = equipeRepository;
        this.tournoiRepository = tournoiRepository;
        this.roundService = roundService;
    }

    /**
     * Liste tous les matchs d'un tournoi.
     *
     * @param tournoiId identifiant du tournoi
     * @return liste des matchs avec scores des équipes
     */
    @Transactional(readOnly = true)
    public List<MatchResponseDto> listMatchesForTournament(UUID tournoiId) {
        ensureTournoiExists(tournoiId);
        return matchRepository.findByRoundTournoiIdOrderByRoundNumeroAscNumeroAsc(tournoiId).stream()
                .map(this::toResponseDto)
                .toList();
    }

    /**
     * Retourne les détails d'un match dans un tournoi.
     *
     * @param tournoiId identifiant du tournoi
     * @param matchId   identifiant du match
     * @return détails du match
     */
    @Transactional(readOnly = true)
    public MatchResponseDto getMatchInTournament(UUID tournoiId, UUID matchId) {
        ensureTournoiExists(tournoiId);
        Match match = matchRepository.findByIdAndRoundTournoiId(matchId, tournoiId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Match " + matchId + " introuvable dans le tournoi " + tournoiId));
        return toResponseDto(match);
    }

    /**
     * Crée un match dans un round et retourne le round mis à jour.
     *
     * @param roundId identifiant du round
     * @param request données du match
     * @return round mis à jour
     */
    @Transactional
    public RoundDetailResponseDto createMatchInRound(UUID roundId, CreateMatchRequestDto request) {
        Round round = findRound(roundId);
        persistMatch(round, request);
        matchRepository.flush();
        return roundService.toDetailDto(findRound(roundId));
    }

    /**
     * Crée un ensemble de matchs dans un round et retourne le round mis à jour.
     *
     * @param roundId  identifiant du round
     * @param requests liste des matchs à créer
     * @return round mis à jour
     */
    @Transactional
    public RoundDetailResponseDto createMatchesInRound(UUID roundId, List<CreateMatchRequestDto> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new BusinessRuleException("La liste des matchs à créer ne peut pas être vide.");
        }
        Round round = findRound(roundId);
        for (CreateMatchRequestDto request : requests) {
            persistMatch(round, request);
        }
        matchRepository.flush();
        return roundService.toDetailDto(findRound(roundId));
    }

    /**
     * Supprime un match d'un round et retourne le round mis à jour.
     *
     * @param roundId identifiant du round
     * @param matchId identifiant du match
     * @return round mis à jour
     */
    @Transactional
    public RoundDetailResponseDto deleteMatchInRound(UUID roundId, UUID matchId) {
        findRound(roundId);
        Match match = matchRepository.findByIdAndRoundId(matchId, roundId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Match " + matchId + " introuvable dans le round " + roundId));
        matchRepository.delete(match);
        matchRepository.flush();
        return roundService.toDetailDto(findRound(roundId));
    }

    /**
     * Met à jour le score d'une équipe dans un match d'un tournoi.
     *
     * @param tournoiId identifiant du tournoi
     * @param matchId   identifiant du match
     * @param request   identifiant de l'équipe et nouveau score
     * @return message confirmant la mise à jour
     */
    @Transactional
    public MessageResponseDto updateMatchPoints(UUID tournoiId, UUID matchId, UpdateMatchScoreRequestDto request) {
        ensureTournoiExists(tournoiId);
        matchRepository.findByIdAndRoundTournoiId(matchId, tournoiId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Match " + matchId + " introuvable dans le tournoi " + tournoiId));

        Participation participation = participationRepository.findByMatchIdAndEquipeId(matchId, request.equipeId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "L'équipe " + request.equipeId() + " ne participe pas au match " + matchId));

        participation.setScore(request.score());
        participationRepository.save(participation);
        return new MessageResponseDto("Score du match mis à jour avec succès.");
    }

    private void persistMatch(Round round, CreateMatchRequestDto request) {
        if (request.id() != null && matchRepository.existsById(request.id())) {
            throw new DuplicateResourceException("Un match existe déjà avec l'identifiant : " + request.id());
        }
        Set<UUID> uniqueEquipeIds = new LinkedHashSet<>(request.equipeIds());
        if (uniqueEquipeIds.size() < 2) {
            throw new BusinessRuleException("Un match doit opposer au moins 2 équipes distinctes.");
        }

        UUID tournoiId = round.getTournoi().getId();
        Match match = new Match(request.id(), request.numero(), round);
        Match savedMatch = matchRepository.saveAndFlush(match);

        for (UUID equipeId : uniqueEquipeIds) {
            Equipe equipe = equipeRepository.findByIdAndTournoiId(equipeId, tournoiId)
                    .orElseThrow(() -> new BusinessRuleException(
                            "L'équipe " + equipeId + " n'appartient pas au tournoi " + tournoiId));
            Participation participation = new Participation(savedMatch, equipe, 0);
            participationRepository.save(participation);
        }
    }

    private MatchResponseDto toResponseDto(Match match) {
        List<ParticipationResponseDto> participations = match.getParticipations().stream()
                .map(p -> new ParticipationResponseDto(p.getEquipe().getId(), p.getEquipe().getNom(), p.getScore()))
                .toList();
        return new MatchResponseDto(match.getId(), match.getNumero(), match.getRound().getId(), participations);
    }

    private Round findRound(UUID roundId) {
        return roundRepository.findById(roundId)
                .orElseThrow(() -> new ResourceNotFoundException("Round introuvable : " + roundId));
    }

    private void ensureTournoiExists(UUID tournoiId) {
        if (!tournoiRepository.existsById(tournoiId)) {
            throw new ResourceNotFoundException("Tournoi introuvable : " + tournoiId);
        }
    }
}
