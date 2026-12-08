package fr.cnd.auxclavierscitoyens.features.jeu.service;

import fr.cnd.auxclavierscitoyens.common.DuplicateResourceException;
import fr.cnd.auxclavierscitoyens.common.MessageResponseDto;
import fr.cnd.auxclavierscitoyens.common.ResourceNotFoundException;
import fr.cnd.auxclavierscitoyens.features.jeu.dto.BaremeResponseDto;
import fr.cnd.auxclavierscitoyens.features.jeu.dto.CreateEvenementRequestDto;
import fr.cnd.auxclavierscitoyens.features.jeu.dto.CreateJeuRequestDto;
import fr.cnd.auxclavierscitoyens.features.jeu.dto.EvenementResponseDto;
import fr.cnd.auxclavierscitoyens.features.jeu.dto.JeuResponseDto;
import fr.cnd.auxclavierscitoyens.features.jeu.dto.JeuSummaryResponseDto;
import fr.cnd.auxclavierscitoyens.features.jeu.dto.UpdateJeuRequestDto;
import fr.cnd.auxclavierscitoyens.features.jeu.dto.UpsertBaremeRequestDto;
import fr.cnd.auxclavierscitoyens.features.jeu.model.Bareme;
import fr.cnd.auxclavierscitoyens.features.jeu.model.BaremeId;
import fr.cnd.auxclavierscitoyens.features.jeu.model.Evenement;
import fr.cnd.auxclavierscitoyens.features.jeu.model.Jeu;
import fr.cnd.auxclavierscitoyens.features.jeu.repository.BaremeRepository;
import fr.cnd.auxclavierscitoyens.features.jeu.repository.EvenementRepository;
import fr.cnd.auxclavierscitoyens.features.jeu.repository.JeuRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Service métier des jeux, évènements et barèmes de points.
 */
@Service
public class JeuService {

    private final JeuRepository jeuRepository;
    private final EvenementRepository evenementRepository;
    private final BaremeRepository baremeRepository;

    /**
     * Initialise le service.
     *
     * @param jeuRepository       dépôt jeu
     * @param evenementRepository dépôt évènement
     * @param baremeRepository    dépôt barème
     */
    public JeuService(
            JeuRepository jeuRepository,
            EvenementRepository evenementRepository,
            BaremeRepository baremeRepository) {
        this.jeuRepository = jeuRepository;
        this.evenementRepository = evenementRepository;
        this.baremeRepository = baremeRepository;
    }

    /**
     * Liste l'ensemble des jeux.
     *
     * @return liste des jeux
     */
    @Transactional(readOnly = true)
    public List<JeuResponseDto> listGames() {
        return jeuRepository.findAll().stream().map(this::toResponseDto).toList();
    }

    /**
     * Crée un nouveau jeu.
     *
     * @param request données de création
     * @return jeu créé
     */
    @Transactional
    public JeuResponseDto createGame(CreateJeuRequestDto request) {
        String titre = request.titre().trim();
        if (jeuRepository.existsByTitreIgnoreCase(titre)) {
            throw new DuplicateResourceException("Un jeu porte déjà le titre : " + titre);
        }
        return toResponseDto(jeuRepository.save(new Jeu(titre, request.urlImage().trim(), blankToNull(request.urlBanniere()))));
    }

    /**
     * Retourne un jeu par ID.
     *
     * @param jeuId identifiant UUID
     * @return détails du jeu
     */
    @Transactional(readOnly = true)
    public JeuResponseDto getGame(UUID jeuId) {
        return toResponseDto(findEntityById(jeuId));
    }

    /**
     * Met à jour un jeu.
     *
     * @param jeuId   identifiant UUID
     * @param request champs à modifier
     * @return jeu mis à jour
     */
    @Transactional
    public JeuResponseDto updateGame(UUID jeuId, UpdateJeuRequestDto request) {
        Jeu jeu = findEntityById(jeuId);
        if (request.titre() != null && !request.titre().isBlank()) {
            String titre = request.titre().trim();
            if (!titre.equalsIgnoreCase(jeu.getTitre()) && jeuRepository.existsByTitreIgnoreCase(titre)) {
                throw new DuplicateResourceException("Un jeu porte déjà le titre : " + titre);
            }
            jeu.setTitre(titre);
        }
        if (request.urlImage() != null && !request.urlImage().isBlank()) {
            jeu.setUrlImage(request.urlImage().trim());
        }
        if (request.urlBanniere() != null) {
            jeu.setUrlBanniere(blankToNull(request.urlBanniere()));
        }
        return toResponseDto(jeuRepository.save(jeu));
    }

    /**
     * Supprime un jeu.
     *
     * @param jeuId identifiant UUID
     * @return message de confirmation
     */
    @Transactional
    public MessageResponseDto deleteGame(UUID jeuId) {
        jeuRepository.delete(findEntityById(jeuId));
        return new MessageResponseDto("Jeu supprimé avec succès.");
    }

    /**
     * Liste tous les évènements.
     *
     * @return liste des évènements
     */
    @Transactional(readOnly = true)
    public List<EvenementResponseDto> listEvenements() {
        return evenementRepository.findAll().stream()
                .map(ev -> new EvenementResponseDto(ev.getId(), ev.getLibelle()))
                .toList();
    }

    /**
     * Crée un nouvel évènement.
     *
     * @param request données de l'évènement
     * @return évènement créé
     */
    @Transactional
    public EvenementResponseDto createEvenement(CreateEvenementRequestDto request) {
        String libelle = request.libelle().trim();
        if (evenementRepository.existsByLibelleIgnoreCase(libelle)) {
            throw new DuplicateResourceException("Un évènement porte déjà le libellé : " + libelle);
        }
        Evenement saved = evenementRepository.save(new Evenement(libelle));
        return new EvenementResponseDto(saved.getId(), saved.getLibelle());
    }

    /**
     * Supprime un évènement.
     *
     * @param evenementId identifiant UUID
     * @return confirmation
     */
    @Transactional
    public MessageResponseDto deleteEvenement(UUID evenementId) {
        evenementRepository.delete(findEvenementById(evenementId));
        return new MessageResponseDto("Évènement supprimé avec succès.");
    }

    /**
     * Liste les barèmes d'un jeu.
     *
     * @param jeuId identifiant du jeu
     * @return barèmes du jeu
     */
    @Transactional(readOnly = true)
    public List<BaremeResponseDto> listBaremesForGame(UUID jeuId) {
        findEntityById(jeuId);
        return baremeRepository.findByJeuId(jeuId).stream()
                .map(b -> new BaremeResponseDto(b.getEvenement().getId(), b.getEvenement().getLibelle(), b.getPoints()))
                .toList();
    }

    /**
     * Crée ou met à jour un barème jeu/évènement.
     *
     * @param jeuId       identifiant du jeu
     * @param evenementId identifiant de l'évènement
     * @param request     points à attribuer
     * @return barème enregistré
     */
    @Transactional
    public BaremeResponseDto upsertBareme(UUID jeuId, UUID evenementId, UpsertBaremeRequestDto request) {
        Jeu jeu = findEntityById(jeuId);
        Evenement evenement = findEvenementById(evenementId);
        Bareme bareme = baremeRepository.findById(new BaremeId(jeuId, evenementId))
                .orElseGet(() -> new Bareme(jeu, evenement, request.points()));
        bareme.setPoints(request.points());
        Bareme saved = baremeRepository.save(bareme);
        return new BaremeResponseDto(evenement.getId(), evenement.getLibelle(), saved.getPoints());
    }

    /**
     * Supprime une entrée de barème d'un jeu.
     *
     * @param jeuId       identifiant du jeu
     * @param evenementId identifiant de l'évènement
     * @return confirmation
     */
    @Transactional
    public MessageResponseDto deleteBareme(UUID jeuId, UUID evenementId) {
        Bareme bareme = baremeRepository.findById(new BaremeId(jeuId, evenementId))
                .orElseThrow(() -> new ResourceNotFoundException("Barème introuvable."));
        baremeRepository.delete(bareme);
        return new MessageResponseDto("Barème supprimé avec succès.");
    }

    /**
     * Charge un jeu ou lève {@link ResourceNotFoundException}.
     *
     * @param jeuId identifiant UUID
     * @return entité {@link Jeu}
     */
    @Transactional(readOnly = true)
    public Jeu findEntityById(UUID jeuId) {
        return jeuRepository.findById(jeuId)
                .orElseThrow(() -> new ResourceNotFoundException("Jeu introuvable : " + jeuId));
    }

    /**
     * Charge un évènement ou lève {@link ResourceNotFoundException}.
     *
     * @param evenementId identifiant UUID
     * @return entité {@link Evenement}
     */
    @Transactional(readOnly = true)
    public Evenement findEvenementById(UUID evenementId) {
        return evenementRepository.findById(evenementId)
                .orElseThrow(() -> new ResourceNotFoundException("Évènement introuvable : " + evenementId));
    }

    /**
     * Convertit un {@link Jeu} en résumé.
     *
     * @param jeu entité source
     * @return DTO résumé
     */
    public JeuSummaryResponseDto toSummaryDto(Jeu jeu) {
        return new JeuSummaryResponseDto(jeu.getId(), jeu.getTitre(), jeu.getUrlImage(), jeu.getUrlBanniere());
    }

    /**
     * Convertit un {@link Jeu} en DTO complet avec ses barèmes.
     *
     * @param jeu entité source
     * @return DTO complet
     */
    public JeuResponseDto toResponseDto(Jeu jeu) {
        List<BaremeResponseDto> baremes = baremeRepository.findByJeuId(jeu.getId()).stream()
                .map(b -> new BaremeResponseDto(b.getEvenement().getId(), b.getEvenement().getLibelle(), b.getPoints()))
                .toList();
        return new JeuResponseDto(jeu.getId(), jeu.getTitre(), jeu.getUrlImage(), jeu.getUrlBanniere(), baremes);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
