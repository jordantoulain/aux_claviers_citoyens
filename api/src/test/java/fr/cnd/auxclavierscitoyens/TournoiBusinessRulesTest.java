package fr.cnd.auxclavierscitoyens;

import fr.cnd.auxclavierscitoyens.common.BusinessRuleException;
import fr.cnd.auxclavierscitoyens.common.DuplicateResourceException;
import fr.cnd.auxclavierscitoyens.features.avatar.service.AvatarService;
import fr.cnd.auxclavierscitoyens.features.equipe.dto.CreateEquipeRequestDto;
import fr.cnd.auxclavierscitoyens.features.equipe.dto.UpdateEquipeRequestDto;
import fr.cnd.auxclavierscitoyens.features.equipe.model.Equipe;
import fr.cnd.auxclavierscitoyens.features.equipe.repository.EquipeRepository;
import fr.cnd.auxclavierscitoyens.features.equipe.service.EquipeService;
import fr.cnd.auxclavierscitoyens.features.jeu.model.Jeu;
import fr.cnd.auxclavierscitoyens.features.jeu.repository.BaremeRepository;
import fr.cnd.auxclavierscitoyens.features.jeu.repository.JeuRepository;
import fr.cnd.auxclavierscitoyens.features.jeu.service.JeuService;
import fr.cnd.auxclavierscitoyens.features.joueur.model.Joueur;
import fr.cnd.auxclavierscitoyens.features.joueur.repository.JoueurRepository;
import fr.cnd.auxclavierscitoyens.features.joueur.service.JoueurService;
import fr.cnd.auxclavierscitoyens.features.match.dto.CreateMatchRequestDto;
import fr.cnd.auxclavierscitoyens.features.match.repository.MatchRepository;
import fr.cnd.auxclavierscitoyens.features.match.repository.ParticipationRepository;
import fr.cnd.auxclavierscitoyens.features.match.service.MatchService;
import fr.cnd.auxclavierscitoyens.features.round.model.Round;
import fr.cnd.auxclavierscitoyens.features.round.repository.RoundRepository;
import fr.cnd.auxclavierscitoyens.features.round.service.RoundService;
import fr.cnd.auxclavierscitoyens.features.tournoi.dto.CreateTournoiRequestDto;
import fr.cnd.auxclavierscitoyens.features.tournoi.model.Tournoi;
import fr.cnd.auxclavierscitoyens.features.tournoi.repository.TournoiRepository;
import fr.cnd.auxclavierscitoyens.features.tournoi.service.TournoiService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires des règles métier de tournois, équipes et matchs.
 */
@ExtendWith(MockitoExtension.class)
class TournoiBusinessRulesTest {

    @Mock
    private TournoiRepository tournoiRepository;
    @Mock
    private JeuRepository jeuRepository;
    @Mock
    private EquipeRepository equipeRepository;
    @Mock
    private RoundRepository roundRepository;
    @Mock
    private JoueurRepository joueurRepository;
    @Mock
    private BaremeRepository baremeRepository;
    @Mock
    private JeuService jeuService;
    @Mock
    private JoueurService joueurService;
    @Mock
    private MatchRepository matchRepository;
    @Mock
    private ParticipationRepository participationRepository;
    @Mock
    private RoundService roundService;

    @Test
    void createTournamentShouldRejectEndDateBeforeStartDate() {
        EquipeService equipeService = new EquipeService(
                equipeRepository, tournoiRepository, joueurRepository, baremeRepository, joueurService, new AvatarService());
        TournoiService tournoiService = new TournoiService(
                tournoiRepository, jeuRepository, equipeRepository, roundRepository, jeuService, equipeService);

        CreateTournoiRequestDto request = new CreateTournoiRequestDto(
                "Tournoi Test",
                UUID.randomUUID(),
                4,
                true,
                LocalDate.of(2026, 5, 10),
                LocalDate.of(2026, 5, 8));

        assertThatThrownBy(() -> tournoiService.createTournament(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("date de fin");
    }

    @Test
    void createTeamShouldRejectWhenTournamentIsFull() {
        UUID tournoiId = UUID.randomUUID();
        Tournoi tournoi = new Tournoi("Cup", true, null, null, 2, new Jeu("LoL", "img"));
        tournoi.setId(tournoiId);

        when(tournoiRepository.findById(tournoiId)).thenReturn(Optional.of(tournoi));
        when(equipeRepository.countByTournoiId(tournoiId)).thenReturn(2L);

        EquipeService equipeService = new EquipeService(
                equipeRepository, tournoiRepository, joueurRepository, baremeRepository, joueurService, new AvatarService());

        assertThatThrownBy(() -> equipeService.createTeam(tournoiId, new CreateEquipeRequestDto("Team 3", null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("capacité maximale");
    }

    @Test
    void createMatchShouldRejectDuplicateTeamIds() {
        UUID tournoiId = UUID.randomUUID();
        UUID roundId = UUID.randomUUID();
        UUID sameTeamId = UUID.randomUUID();

        Tournoi tournoi = new Tournoi("Cup", true, null, null, 4, new Jeu("RL", "img"));
        tournoi.setId(tournoiId);
        Round round = new Round(roundId, 1, tournoi);

        when(roundRepository.findById(roundId)).thenReturn(Optional.of(round));

        MatchService matchService = new MatchService(
                matchRepository, participationRepository, roundRepository, equipeRepository, tournoiRepository, roundService);

        CreateMatchRequestDto request = new CreateMatchRequestDto(null, 1, List.of(sameTeamId, sameTeamId));

        assertThatThrownBy(() -> matchService.createMatchInRound(roundId, request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("2 équipes distinctes");
    }

    @Test
    void createTeamShouldRejectDuplicateNameInSameTournament() {
        UUID tournoiId = UUID.randomUUID();
        Tournoi tournoi = new Tournoi("Cup", true, null, null, 4, new Jeu("LoL", "img"));
        tournoi.setId(tournoiId);

        when(tournoiRepository.findById(tournoiId)).thenReturn(Optional.of(tournoi));
        when(equipeRepository.countByTournoiId(tournoiId)).thenReturn(1L);
        when(equipeRepository.existsByTournoiIdAndNomIgnoreCase(tournoiId, "Alpha")).thenReturn(true);

        EquipeService equipeService = new EquipeService(
                equipeRepository, tournoiRepository, joueurRepository, baremeRepository, joueurService, new AvatarService());

        assertThatThrownBy(() -> equipeService.createTeam(tournoiId, new CreateEquipeRequestDto(" Alpha ", null)))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Alpha");
    }

    @Test
    void updateTeamShouldRejectDuplicateNameInSameTournament() {
        UUID tournoiId = UUID.randomUUID();
        UUID equipeId = UUID.randomUUID();
        Tournoi tournoi = new Tournoi("Cup", true, null, null, 4, new Jeu("LoL", "img"));
        tournoi.setId(tournoiId);
        Equipe equipe = new Equipe("Bravo", null, tournoi);
        equipe.setId(equipeId);

        when(tournoiRepository.existsById(tournoiId)).thenReturn(true);
        when(equipeRepository.findByIdAndTournoiId(equipeId, tournoiId)).thenReturn(Optional.of(equipe));
        when(equipeRepository.existsByTournoiIdAndNomIgnoreCase(tournoiId, "Alpha")).thenReturn(true);

        EquipeService equipeService = new EquipeService(
                equipeRepository, tournoiRepository, joueurRepository, baremeRepository, joueurService, new AvatarService());

        assertThatThrownBy(() -> equipeService.updateTeam(tournoiId, equipeId, new UpdateEquipeRequestDto("Alpha", null, null)))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Alpha");
    }

    @Test
    void addPlayerToTeamShouldRejectPlayerAlreadyInAnotherTeamOfSameTournament() {
        UUID tournoiId = UUID.randomUUID();
        UUID equipe1Id = UUID.randomUUID();
        UUID equipe2Id = UUID.randomUUID();
        UUID joueurId = UUID.randomUUID();

        Tournoi tournoi = new Tournoi("Cup", true, null, null, 4, new Jeu("LoL", "img"));
        tournoi.setId(tournoiId);
        Equipe equipe1 = new Equipe("Alpha", null, tournoi);
        equipe1.setId(equipe1Id);
        Equipe equipe2 = new Equipe("Bravo", null, tournoi);
        equipe2.setId(equipe2Id);
        Joueur joueur = new Joueur("Hawk01", null);
        joueur.setId(joueurId);

        when(tournoiRepository.existsById(tournoiId)).thenReturn(true);
        when(equipeRepository.findByIdAndTournoiId(equipe2Id, tournoiId)).thenReturn(Optional.of(equipe2));
        when(joueurRepository.findById(joueurId)).thenReturn(Optional.of(joueur));
        when(equipeRepository.findByTournoiIdAndJoueursId(tournoiId, joueurId)).thenReturn(List.of(equipe1));

        EquipeService equipeService = new EquipeService(
                equipeRepository, tournoiRepository, joueurRepository, baremeRepository, joueurService, new AvatarService());

        assertThatThrownBy(() -> equipeService.addPlayerToTeam(tournoiId, equipe2Id, joueurId))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Alpha");
    }

    @Test
    void addPlayerToTeamShouldRejectPlayerAlreadyInSameTeam() {
        UUID tournoiId = UUID.randomUUID();
        UUID equipeId = UUID.randomUUID();
        UUID joueurId = UUID.randomUUID();

        Tournoi tournoi = new Tournoi("Cup", true, null, null, 4, new Jeu("LoL", "img"));
        tournoi.setId(tournoiId);
        Equipe equipe = new Equipe("Alpha", null, tournoi);
        equipe.setId(equipeId);
        Joueur joueur = new Joueur("Hawk01", null);
        joueur.setId(joueurId);
        equipe.ajouterJoueur(joueur);

        when(tournoiRepository.existsById(tournoiId)).thenReturn(true);
        when(equipeRepository.findByIdAndTournoiId(equipeId, tournoiId)).thenReturn(Optional.of(equipe));
        when(joueurRepository.findById(joueurId)).thenReturn(Optional.of(joueur));

        EquipeService equipeService = new EquipeService(
                equipeRepository, tournoiRepository, joueurRepository, baremeRepository, joueurService, new AvatarService());

        assertThatThrownBy(() -> equipeService.addPlayerToTeam(tournoiId, equipeId, joueurId))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("déjà à cette équipe");
    }
}
