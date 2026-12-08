package fr.cnd.auxclavierscitoyens.features.equipe.service;

import fr.cnd.auxclavierscitoyens.common.BusinessRuleException;
import fr.cnd.auxclavierscitoyens.common.DuplicateResourceException;
import fr.cnd.auxclavierscitoyens.common.MessageResponseDto;
import fr.cnd.auxclavierscitoyens.common.ResourceNotFoundException;
import fr.cnd.auxclavierscitoyens.features.avatar.service.AvatarService;
import fr.cnd.auxclavierscitoyens.features.equipe.dto.CreateEquipeRequestDto;
import fr.cnd.auxclavierscitoyens.features.equipe.dto.EquipeResponseDto;
import fr.cnd.auxclavierscitoyens.features.equipe.dto.UpdateEquipeRequestDto;
import fr.cnd.auxclavierscitoyens.features.equipe.model.Equipe;
import fr.cnd.auxclavierscitoyens.features.equipe.repository.EquipeRepository;
import fr.cnd.auxclavierscitoyens.features.jeu.model.Bareme;
import fr.cnd.auxclavierscitoyens.features.jeu.model.BaremeId;
import fr.cnd.auxclavierscitoyens.features.jeu.repository.BaremeRepository;
import fr.cnd.auxclavierscitoyens.features.joueur.dto.JoueurResponseDto;
import fr.cnd.auxclavierscitoyens.features.joueur.model.Joueur;
import fr.cnd.auxclavierscitoyens.features.joueur.repository.JoueurRepository;
import fr.cnd.auxclavierscitoyens.features.joueur.service.JoueurService;
import fr.cnd.auxclavierscitoyens.features.tournoi.model.Tournoi;
import fr.cnd.auxclavierscitoyens.features.tournoi.repository.TournoiRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Service métier de gestion des équipes inscrites à un tournoi.
 */
@Service
public class EquipeService {

    private final EquipeRepository equipeRepository;
    private final TournoiRepository tournoiRepository;
    private final JoueurRepository joueurRepository;
    private final BaremeRepository baremeRepository;
    private final JoueurService joueurService;
    private final AvatarService avatarService;

    /**
     * Initialise le service des équipes.
     *
     * @param equipeRepository  dépôt JPA équipe
     * @param tournoiRepository dépôt JPA tournoi
     * @param joueurRepository  dépôt JPA joueur
     * @param baremeRepository  dépôt JPA barème
     * @param joueurService     service joueur
     * @param avatarService     service interne de génération d'avatars SVG
     */
    public EquipeService(
            EquipeRepository equipeRepository,
            TournoiRepository tournoiRepository,
            JoueurRepository joueurRepository,
            BaremeRepository baremeRepository,
            JoueurService joueurService,
            AvatarService avatarService) {
        this.equipeRepository = equipeRepository;
        this.tournoiRepository = tournoiRepository;
        this.joueurRepository = joueurRepository;
        this.baremeRepository = baremeRepository;
        this.joueurService = joueurService;
        this.avatarService = avatarService;
    }

    /**
     * Liste les équipes inscrites à un tournoi.
     *
     * @param tournoiId identifiant du tournoi
     * @return liste des équipes
     */
    @Transactional(readOnly = true)
    public List<EquipeResponseDto> listTeamsForTournament(UUID tournoiId) {
        ensureTournoiExists(tournoiId);
        return equipeRepository.findByTournoiId(tournoiId).stream()
                .map(this::toResponseDto)
                .toList();
    }

    /**
     * Inscrit une nouvelle équipe dans un tournoi.
     *
     * @param tournoiId identifiant du tournoi
     * @param request   données de l'équipe
     * @return équipe créée
     */
    @Transactional
    public EquipeResponseDto createTeam(UUID tournoiId, CreateEquipeRequestDto request) {
        Tournoi tournoi = findTournoi(tournoiId);
        long currentCount = equipeRepository.countByTournoiId(tournoiId);
        if (currentCount >= tournoi.getNbEquipes()) {
            throw new BusinessRuleException("Le tournoi a atteint sa capacité maximale de " + tournoi.getNbEquipes() + " équipes.");
        }
        String nom = request.nom().trim();
        if (equipeRepository.existsByTournoiIdAndNomIgnoreCase(tournoiId, nom)) {
            throw new DuplicateResourceException(
                    "Une équipe porte déjà le nom « " + nom + " » dans ce tournoi.");
        }
        String urlImage = request.urlImage() == null || request.urlImage().isBlank()
                ? avatarService.buildEquipeLogoUrl(nom)
                : request.urlImage().trim();
        Equipe saved = equipeRepository.save(new Equipe(nom, urlImage, tournoi));
        return toResponseDto(saved);
    }

    /**
     * Retourne une équipe inscrite dans un tournoi.
     *
     * @param tournoiId identifiant du tournoi
     * @param equipeId  identifiant de l'équipe
     * @return détails de l'équipe
     */
    @Transactional(readOnly = true)
    public EquipeResponseDto findTeam(UUID tournoiId, UUID equipeId) {
        return toResponseDto(findEquipeInTournoi(tournoiId, equipeId));
    }

    /**
     * Met à jour une équipe dans un tournoi.
     *
     * @param tournoiId identifiant du tournoi
     * @param equipeId  identifiant de l'équipe
     * @param request   champs à modifier
     * @return équipe mise à jour
     */
    @Transactional
    public EquipeResponseDto updateTeam(UUID tournoiId, UUID equipeId, UpdateEquipeRequestDto request) {
        Equipe equipe = findEquipeInTournoi(tournoiId, equipeId);
        boolean nomUpdated = false;
        if (request.nom() != null && !request.nom().isBlank()) {
            String nom = request.nom().trim();
            if (!nom.equalsIgnoreCase(equipe.getNom())
                    && equipeRepository.existsByTournoiIdAndNomIgnoreCase(tournoiId, nom)) {
                throw new DuplicateResourceException(
                        "Une équipe porte déjà le nom « " + nom + " » dans ce tournoi.");
            }
            equipe.setNom(nom);
            nomUpdated = true;
        }
        if (request.urlImage() != null) {
            equipe.setUrlImage(request.urlImage().isBlank()
                    ? avatarService.buildEquipeLogoUrl(equipe.getNom())
                    : request.urlImage().trim());
        } else if (nomUpdated && (equipe.getUrlImage() == null
                || equipe.getUrlImage().startsWith(AvatarService.EQUIPE_LOGO_PREFIX))) {
            equipe.setUrlImage(avatarService.buildEquipeLogoUrl(equipe.getNom()));
        }
        if (request.points() != null) {
            equipe.setPoints(request.points());
        }
        return toResponseDto(equipeRepository.save(equipe));
    }

    /**
     * Retire une équipe d'un tournoi.
     *
     * @param tournoiId identifiant du tournoi
     * @param equipeId  identifiant de l'équipe
     * @return message de confirmation
     */
    @Transactional
    public MessageResponseDto removeTeam(UUID tournoiId, UUID equipeId) {
        Equipe equipe = findEquipeInTournoi(tournoiId, equipeId);
        equipeRepository.delete(equipe);
        return new MessageResponseDto("Équipe retirée du tournoi avec succès.");
    }

    /**
     * Ajoute un joueur existant à une équipe d'un tournoi.
     *
     * @param tournoiId identifiant du tournoi
     * @param equipeId  identifiant de l'équipe
     * @param joueurId  identifiant du joueur
     * @return équipe avec sa liste de joueurs mise à jour
     */
    @Transactional
    public EquipeResponseDto addPlayerToTeam(UUID tournoiId, UUID equipeId, UUID joueurId) {
        Equipe equipe = findEquipeInTournoi(tournoiId, equipeId);
        Joueur joueur = joueurRepository.findById(joueurId)
                .orElseThrow(() -> new ResourceNotFoundException("Joueur introuvable : " + joueurId));
        if (equipe.getJoueurs().stream().anyMatch(j -> joueurId.equals(j.getId()))) {
            throw new BusinessRuleException(
                    "Le joueur « " + joueur.getTagname() + " » appartient déjà à cette équipe.");
        }
        List<Equipe> existingTeams = equipeRepository.findByTournoiIdAndJoueursId(tournoiId, joueurId);
        if (!existingTeams.isEmpty()) {
            Equipe existingTeam = existingTeams.get(0);
            if (existingTeam.getId().equals(equipeId)) {
                throw new BusinessRuleException(
                        "Le joueur « " + joueur.getTagname() + " » appartient déjà à cette équipe.");
            }
            throw new BusinessRuleException(
                    "Le joueur « " + joueur.getTagname() + " » appartient déjà à l'équipe « "
                            + existingTeam.getNom() + " » dans ce tournoi.");
        }
        equipe.ajouterJoueur(joueur);
        return toResponseDto(equipeRepository.save(equipe));
    }

    /**
     * Retire un joueur d'une équipe d'un tournoi tout en conservant le joueur en base.
     *
     * @param tournoiId identifiant du tournoi
     * @param equipeId  identifiant de l'équipe
     * @param joueurId  identifiant du joueur
     * @return équipe avec sa liste de joueurs mise à jour
     */
    @Transactional
    public EquipeResponseDto removePlayerFromTeam(UUID tournoiId, UUID equipeId, UUID joueurId) {
        Equipe equipe = findEquipeInTournoi(tournoiId, equipeId);
        Joueur joueur = joueurRepository.findById(joueurId)
                .orElseThrow(() -> new ResourceNotFoundException("Joueur introuvable : " + joueurId));
        equipe.retirerJoueur(joueur);
        return toResponseDto(equipeRepository.save(equipe));
    }

    /**
     * Attribue des points de classement à une équipe selon le barème du jeu pour un évènement donné.
     *
     * @param tournoiId   identifiant du tournoi
     * @param equipeId    identifiant de l'équipe
     * @param evenementId identifiant de l'évènement déclencheur
     * @return équipe mise à jour avec son nouveau total de points
     */
    @Transactional
    public EquipeResponseDto awardEventPoints(UUID tournoiId, UUID equipeId, UUID evenementId) {
        Equipe equipe = findEquipeInTournoi(tournoiId, equipeId);
        UUID jeuId = equipe.getTournoi().getJeu().getId();
        Bareme bareme = baremeRepository.findById(new BaremeId(jeuId, evenementId))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Aucun barème défini pour cet évènement sur le jeu du tournoi."));
        equipe.setPoints(equipe.getPoints() + bareme.getPoints());
        return toResponseDto(equipeRepository.save(equipe));
    }

    /**
     * Convertit une entité {@link Equipe} en DTO.
     *
     * @param equipe entité source
     * @return DTO de réponse
     */
    public EquipeResponseDto toResponseDto(Equipe equipe) {
        List<JoueurResponseDto> joueurs = equipe.getJoueurs().stream()
                .sorted(Comparator.comparing(Joueur::getTagname, String.CASE_INSENSITIVE_ORDER))
                .map(joueurService::toResponseDto)
                .toList();
        return new EquipeResponseDto(
                equipe.getId(),
                equipe.getNom(),
                equipe.getUrlImage(),
                equipe.getPoints(),
                equipe.getTournoi().getId(),
                joueurs);
    }

    private Tournoi findTournoi(UUID tournoiId) {
        return tournoiRepository.findById(tournoiId)
                .orElseThrow(() -> new ResourceNotFoundException("Tournoi introuvable : " + tournoiId));
    }

    private void ensureTournoiExists(UUID tournoiId) {
        if (!tournoiRepository.existsById(tournoiId)) {
            throw new ResourceNotFoundException("Tournoi introuvable : " + tournoiId);
        }
    }

    private Equipe findEquipeInTournoi(UUID tournoiId, UUID equipeId) {
        ensureTournoiExists(tournoiId);
        return equipeRepository.findByIdAndTournoiId(equipeId, tournoiId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Équipe " + equipeId + " introuvable dans le tournoi " + tournoiId));
    }
}
