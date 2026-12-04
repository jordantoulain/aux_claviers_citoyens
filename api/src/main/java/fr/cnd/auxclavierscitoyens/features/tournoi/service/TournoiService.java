package fr.cnd.auxclavierscitoyens.features.tournoi.service;

import fr.cnd.auxclavierscitoyens.common.BusinessRuleException;
import fr.cnd.auxclavierscitoyens.common.MessageResponseDto;
import fr.cnd.auxclavierscitoyens.common.ResourceNotFoundException;
import fr.cnd.auxclavierscitoyens.features.equipe.dto.EquipeResponseDto;
import fr.cnd.auxclavierscitoyens.features.equipe.repository.EquipeRepository;
import fr.cnd.auxclavierscitoyens.features.equipe.service.EquipeService;
import fr.cnd.auxclavierscitoyens.features.jeu.model.Jeu;
import fr.cnd.auxclavierscitoyens.features.jeu.repository.JeuRepository;
import fr.cnd.auxclavierscitoyens.features.jeu.service.JeuService;
import fr.cnd.auxclavierscitoyens.features.match.model.Match;
import fr.cnd.auxclavierscitoyens.features.round.dto.RoundSummaryResponseDto;
import fr.cnd.auxclavierscitoyens.features.round.repository.RoundRepository;
import fr.cnd.auxclavierscitoyens.features.tournoi.dto.CreateTournoiRequestDto;
import fr.cnd.auxclavierscitoyens.features.tournoi.dto.TournoiDetailResponseDto;
import fr.cnd.auxclavierscitoyens.features.tournoi.dto.TournoiSummaryResponseDto;
import fr.cnd.auxclavierscitoyens.features.tournoi.dto.UpdateTournoiRequestDto;
import fr.cnd.auxclavierscitoyens.features.tournoi.model.Tournoi;
import fr.cnd.auxclavierscitoyens.features.tournoi.repository.TournoiRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Service métier de gestion des tournois et de leur classement.
 */
@Service
public class TournoiService {

    private final TournoiRepository tournoiRepository;
    private final JeuRepository jeuRepository;
    private final EquipeRepository equipeRepository;
    private final RoundRepository roundRepository;
    private final JeuService jeuService;
    private final EquipeService equipeService;

    /**
     * Initialise le service tournoi.
     *
     * @param tournoiRepository dépôt JPA tournoi
     * @param jeuRepository     dépôt JPA jeu
     * @param equipeRepository  dépôt JPA équipe
     * @param roundRepository   dépôt JPA round
     * @param jeuService        service jeu
     * @param equipeService     service équipe
     */
    public TournoiService(
            TournoiRepository tournoiRepository,
            JeuRepository jeuRepository,
            EquipeRepository equipeRepository,
            RoundRepository roundRepository,
            JeuService jeuService,
            EquipeService equipeService) {
        this.tournoiRepository = tournoiRepository;
        this.jeuRepository = jeuRepository;
        this.equipeRepository = equipeRepository;
        this.roundRepository = roundRepository;
        this.jeuService = jeuService;
        this.equipeService = equipeService;
    }

    /**
     * Liste les tournois avec filtres optionnels par jeu, statut ou recherche textuelle.
     *
     * @param jeuId  identifiant du jeu (optionnel)
     * @param statut état actif/inactif (optionnel)
     * @param search fragment de nom ou titre de jeu (optionnel)
     * @return liste des résumés de tournois
     */
    @Transactional(readOnly = true)
    public List<TournoiSummaryResponseDto> listTournaments(UUID jeuId, Boolean statut, String search) {
        String query = search == null ? "" : search.trim().toLowerCase();
        return tournoiRepository.findAll().stream()
                .filter(t -> jeuId == null || t.getJeu().getId().equals(jeuId))
                .filter(t -> statut == null || t.isStatut() == statut)
                .filter(t -> query.isEmpty()
                        || t.getNom().toLowerCase().contains(query)
                        || t.getJeu().getTitre().toLowerCase().contains(query))
                .map(this::toSummaryDto)
                .toList();
    }

    /**
     * Crée un nouveau tournoi.
     *
     * @param request données du tournoi
     * @return détails du tournoi créé
     */
    @Transactional
    public TournoiDetailResponseDto createTournament(CreateTournoiRequestDto request) {
        validateDates(request.dateDebut(), request.dateFin());
        Jeu jeu = findJeu(request.jeuId());
        boolean statut = Boolean.TRUE.equals(request.statut());
        Tournoi tournoi = new Tournoi(
                request.nom().trim(),
                statut,
                request.dateDebut(),
                request.dateFin(),
                request.nbEquipes(),
                jeu);
        return toDetailDto(tournoiRepository.save(tournoi));
    }

    /**
     * Retourne les détails complets d'un tournoi.
     *
     * @param tournoiId identifiant UUID
     * @return détails du tournoi
     */
    @Transactional(readOnly = true)
    public TournoiDetailResponseDto getTournament(UUID tournoiId) {
        return toDetailDto(findEntityById(tournoiId));
    }

    /**
     * Met à jour un tournoi existant.
     *
     * @param tournoiId identifiant UUID
     * @param request   champs à modifier
     * @return détails du tournoi mis à jour
     */
    @Transactional
    public TournoiDetailResponseDto updateTournament(UUID tournoiId, UpdateTournoiRequestDto request) {
        Tournoi tournoi = findEntityById(tournoiId);
        if (request.nom() != null && !request.nom().isBlank()) {
            tournoi.setNom(request.nom().trim());
        }
        if (request.jeuId() != null) {
            tournoi.setJeu(findJeu(request.jeuId()));
        }
        if (request.statut() != null) {
            tournoi.setStatut(request.statut());
        }
        LocalDate debut = request.dateDebut() != null ? request.dateDebut() : tournoi.getDateDebut();
        LocalDate fin = request.dateFin() != null ? request.dateFin() : tournoi.getDateFin();
        validateDates(debut, fin);
        tournoi.setDateDebut(debut);
        tournoi.setDateFin(fin);

        if (request.nbEquipes() != null) {
            long registered = equipeRepository.countByTournoiId(tournoiId);
            if (request.nbEquipes() < registered) {
                throw new BusinessRuleException(
                        "Le nombre maximal d'équipes ne peut pas être inférieur aux " + registered + " équipes déjà inscrites.");
            }
            tournoi.setNbEquipes(request.nbEquipes());
        }
        return toDetailDto(tournoiRepository.save(tournoi));
    }

    /**
     * Supprime définitivement un tournoi.
     *
     * @param tournoiId identifiant UUID
     * @return confirmation de suppression
     */
    @Transactional
    public MessageResponseDto deleteTournament(UUID tournoiId) {
        tournoiRepository.delete(findEntityById(tournoiId));
        return new MessageResponseDto("Tournoi supprimé avec succès.");
    }

    /**
     * Calcule le classement des équipes d'un tournoi par points décroissants.
     *
     * @param tournoiId identifiant UUID
     * @return liste ordonnée des équipes
     */
    @Transactional(readOnly = true)
    public List<EquipeResponseDto> getClassement(UUID tournoiId) {
        findEntityById(tournoiId);
        return equipeRepository.findByTournoiIdOrderByPointsDescNomAsc(tournoiId).stream()
                .map(equipeService::toResponseDto)
                .toList();
    }

    /**
     * Charge un tournoi ou lève {@link ResourceNotFoundException}.
     *
     * @param tournoiId identifiant UUID
     * @return entité {@link Tournoi}
     */
    @Transactional(readOnly = true)
    public Tournoi findEntityById(UUID tournoiId) {
        return tournoiRepository.findById(tournoiId)
                .orElseThrow(() -> new ResourceNotFoundException("Tournoi introuvable : " + tournoiId));
    }

    /**
     * Convertit un {@link Tournoi} en DTO détaillé.
     *
     * @param tournoi entité source
     * @return DTO détaillé
     */
    @Transactional(readOnly = true)
    public TournoiDetailResponseDto toDetailDto(Tournoi tournoi) {
        List<EquipeResponseDto> equipes = equipeRepository.findByTournoiId(tournoi.getId()).stream()
                .map(equipeService::toResponseDto)
                .toList();
        List<RoundSummaryResponseDto> rounds = roundRepository.findByTournoiIdOrderByNumeroAsc(tournoi.getId()).stream()
                .map(r -> new RoundSummaryResponseDto(
                        r.getId(),
                        r.getNumero(),
                        r.getMatches().stream().map(Match::getId).toList()))
                .toList();
        return new TournoiDetailResponseDto(
                tournoi.getId(),
                tournoi.getNom(),
                tournoi.isStatut(),
                tournoi.getDateDebut(),
                tournoi.getDateFin(),
                tournoi.getNbEquipes(),
                jeuService.toSummaryDto(tournoi.getJeu()),
                equipes,
                rounds);
    }

    private TournoiSummaryResponseDto toSummaryDto(Tournoi tournoi) {
        return new TournoiSummaryResponseDto(
                tournoi.getId(),
                tournoi.getNom(),
                tournoi.isStatut(),
                tournoi.getDateDebut(),
                tournoi.getDateFin(),
                tournoi.getNbEquipes(),
                jeuService.toSummaryDto(tournoi.getJeu()));
    }

    private Jeu findJeu(UUID jeuId) {
        return jeuRepository.findById(jeuId)
                .orElseThrow(() -> new ResourceNotFoundException("Jeu introuvable : " + jeuId));
    }

    private void validateDates(LocalDate dateDebut, LocalDate dateFin) {
        if (dateDebut != null && dateFin != null && dateFin.isBefore(dateDebut)) {
            throw new BusinessRuleException("La date de fin ne peut pas être antérieure à la date de début.");
        }
    }
}
