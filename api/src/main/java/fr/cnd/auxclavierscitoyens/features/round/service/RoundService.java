package fr.cnd.auxclavierscitoyens.features.round.service;

import fr.cnd.auxclavierscitoyens.common.BusinessRuleException;
import fr.cnd.auxclavierscitoyens.common.DuplicateResourceException;
import fr.cnd.auxclavierscitoyens.common.ResourceNotFoundException;
import fr.cnd.auxclavierscitoyens.features.match.dto.MatchResponseDto;
import fr.cnd.auxclavierscitoyens.features.match.dto.ParticipationResponseDto;
import fr.cnd.auxclavierscitoyens.features.match.model.Match;
import fr.cnd.auxclavierscitoyens.features.round.dto.CreateRoundItemRequestDto;
import fr.cnd.auxclavierscitoyens.features.round.dto.RoundDetailResponseDto;
import fr.cnd.auxclavierscitoyens.features.round.dto.RoundSummaryResponseDto;
import fr.cnd.auxclavierscitoyens.features.round.model.Round;
import fr.cnd.auxclavierscitoyens.features.round.repository.RoundRepository;
import fr.cnd.auxclavierscitoyens.features.tournoi.dto.TournoiDetailResponseDto;
import fr.cnd.auxclavierscitoyens.features.tournoi.model.Tournoi;
import fr.cnd.auxclavierscitoyens.features.tournoi.repository.TournoiRepository;
import fr.cnd.auxclavierscitoyens.features.tournoi.service.TournoiService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Service métier de gestion des rounds d'un tournoi.
 */
@Service
public class RoundService {

    private final RoundRepository roundRepository;
    private final TournoiRepository tournoiRepository;
    private final TournoiService tournoiService;

    /**
     * Initialise le service des rounds.
     *
     * @param roundRepository   dépôt JPA round
     * @param tournoiRepository dépôt JPA tournoi
     * @param tournoiService    service tournoi
     */
    public RoundService(
            RoundRepository roundRepository,
            TournoiRepository tournoiRepository,
            TournoiService tournoiService) {
        this.roundRepository = roundRepository;
        this.tournoiRepository = tournoiRepository;
        this.tournoiService = tournoiService;
    }

    /**
     * Liste les rounds d'un tournoi avec les identifiants de leurs matchs.
     *
     * @param tournoiId identifiant du tournoi
     * @return liste des résumés de rounds
     */
    @Transactional(readOnly = true)
    public List<RoundSummaryResponseDto> listRoundsForTournament(UUID tournoiId) {
        ensureTournoiExists(tournoiId);
        return roundRepository.findByTournoiIdOrderByNumeroAsc(tournoiId).stream()
                .map(r -> new RoundSummaryResponseDto(
                        r.getId(),
                        r.getNumero(),
                        r.getMatches().stream().map(Match::getId).toList()))
                .toList();
    }

    /**
     * Retourne les détails d'un round dans un tournoi.
     *
     * @param tournoiId identifiant du tournoi
     * @param roundId   identifiant du round
     * @return détails du round
     */
    @Transactional(readOnly = true)
    public RoundDetailResponseDto getRoundInTournament(UUID tournoiId, UUID roundId) {
        ensureTournoiExists(tournoiId);
        Round round = roundRepository.findByIdAndTournoiId(roundId, tournoiId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Round " + roundId + " introuvable dans le tournoi " + tournoiId));
        return toDetailDto(round);
    }

    /**
     * Crée un lot de rounds dans un tournoi et retourne le tournoi mis à jour.
     *
     * @param tournoiId identifiant du tournoi
     * @param items     tableau de rounds à créer
     * @return tournoi mis à jour avec ses rounds
     */
    @Transactional
    public TournoiDetailResponseDto createRoundsInTournament(UUID tournoiId, List<CreateRoundItemRequestDto> items) {
        if (items == null || items.isEmpty()) {
            throw new BusinessRuleException("La liste des rounds à créer ne peut pas être vide.");
        }
        Tournoi tournoi = tournoiRepository.findById(tournoiId)
                .orElseThrow(() -> new ResourceNotFoundException("Tournoi introuvable : " + tournoiId));

        for (CreateRoundItemRequestDto item : items) {
            if (item.id() != null && roundRepository.existsById(item.id())) {
                throw new DuplicateResourceException("Un round existe déjà avec l'identifiant : " + item.id());
            }
            Round round = new Round(item.id(), item.numero(), tournoi);
            roundRepository.saveAndFlush(round);
        }
        return tournoiService.getTournament(tournoiId);
    }

    /**
     * Supprime un round d'un tournoi et retourne le tournoi mis à jour.
     *
     * @param tournoiId identifiant du tournoi
     * @param roundId   identifiant du round
     * @return tournoi mis à jour
     */
    @Transactional
    public TournoiDetailResponseDto deleteRoundInTournament(UUID tournoiId, UUID roundId) {
        ensureTournoiExists(tournoiId);
        Round round = roundRepository.findByIdAndTournoiId(roundId, tournoiId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Round " + roundId + " introuvable dans le tournoi " + tournoiId));
        roundRepository.delete(round);
        roundRepository.flush();
        return tournoiService.getTournament(tournoiId);
    }

    /**
     * Charge un round par ID ou lève {@link ResourceNotFoundException}.
     *
     * @param roundId identifiant UUID
     * @return entité {@link Round}
     */
    @Transactional(readOnly = true)
    public Round findEntityById(UUID roundId) {
        return roundRepository.findById(roundId)
                .orElseThrow(() -> new ResourceNotFoundException("Round introuvable : " + roundId));
    }

    /**
     * Convertit un {@link Round} en DTO détaillé avec ses matchs.
     *
     * @param round entité source
     * @return DTO détaillé
     */
    @Transactional(readOnly = true)
    public RoundDetailResponseDto toDetailDto(Round round) {
        List<MatchResponseDto> matches = round.getMatches().stream()
                .map(m -> new MatchResponseDto(
                        m.getId(),
                        m.getNumero(),
                        round.getId(),
                        m.getParticipations().stream()
                                .map(p -> new ParticipationResponseDto(
                                        p.getEquipe().getId(),
                                        p.getEquipe().getNom(),
                                        p.getScore()))
                                .toList()))
                .toList();
        return new RoundDetailResponseDto(round.getId(), round.getNumero(), round.getTournoi().getId(), matches);
    }

    private void ensureTournoiExists(UUID tournoiId) {
        if (!tournoiRepository.existsById(tournoiId)) {
            throw new ResourceNotFoundException("Tournoi introuvable : " + tournoiId);
        }
    }
}
