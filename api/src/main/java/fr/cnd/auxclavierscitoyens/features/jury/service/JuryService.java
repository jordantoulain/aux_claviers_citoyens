package fr.cnd.auxclavierscitoyens.features.jury.service;

import fr.cnd.auxclavierscitoyens.common.DuplicateResourceException;
import fr.cnd.auxclavierscitoyens.common.MessageResponseDto;
import fr.cnd.auxclavierscitoyens.common.ResourceNotFoundException;
import fr.cnd.auxclavierscitoyens.features.auth.model.UserPrincipal;
import fr.cnd.auxclavierscitoyens.features.auth.service.PasswordPolicy;
import fr.cnd.auxclavierscitoyens.features.jury.dto.CreateJuryRequestDto;
import fr.cnd.auxclavierscitoyens.features.jury.dto.JuryResponseDto;
import fr.cnd.auxclavierscitoyens.features.jury.dto.TournoiAttribueDto;
import fr.cnd.auxclavierscitoyens.features.tournoi.model.Tournoi;
import fr.cnd.auxclavierscitoyens.features.tournoi.repository.TournoiRepository;
import fr.cnd.auxclavierscitoyens.features.utilisateur.model.RoleUtilisateur;
import fr.cnd.auxclavierscitoyens.features.utilisateur.model.Utilisateur;
import fr.cnd.auxclavierscitoyens.features.utilisateur.repository.UtilisateurRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Gestion des comptes jury (réservée aux administrateurs) et contrôle d'accès d'un jury aux
 * tournois qui lui sont attribués.
 */
@Service
public class JuryService {

    private final UtilisateurRepository utilisateurRepository;
    private final TournoiRepository tournoiRepository;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicy passwordPolicy;

    /**
     * Initialise le service.
     *
     * @param utilisateurRepository dépôt des comptes
     * @param tournoiRepository     dépôt des tournois
     * @param passwordEncoder       encodeur de mots de passe (Argon2id)
     * @param passwordPolicy        politique de mot de passe
     */
    public JuryService(
            UtilisateurRepository utilisateurRepository,
            TournoiRepository tournoiRepository,
            PasswordEncoder passwordEncoder,
            PasswordPolicy passwordPolicy) {
        this.utilisateurRepository = utilisateurRepository;
        this.tournoiRepository = tournoiRepository;
        this.passwordEncoder = passwordEncoder;
        this.passwordPolicy = passwordPolicy;
    }

    /**
     * Liste les comptes jury.
     *
     * @return jurys triés par e-mail
     */
    @Transactional(readOnly = true)
    public List<JuryResponseDto> lister() {
        List<Utilisateur> jurys = utilisateurRepository.findByRoleOrderByEmailAsc(RoleUtilisateur.JURY);
        Map<UUID, Tournoi> tournois = tournoiRepository.findAllById(jurys.stream()
                        .flatMap(j -> j.getTournoisAttribues().stream()).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Tournoi::getId, Function.identity()));
        return jurys.stream().map(j -> toDto(j, tournois)).toList();
    }

    /**
     * Crée un compte jury. Il devra configurer sa double authentification à sa première connexion.
     *
     * @param request données du compte
     * @return jury créé
     */
    @Transactional
    public JuryResponseDto creer(CreateJuryRequestDto request) {
        String email = request.email().trim().toLowerCase();
        String nom = request.nom() == null || request.nom().isBlank() ? null : request.nom().trim();
        passwordPolicy.validate(request.motDePasse(), email, nom);
        if (utilisateurRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Un compte utilise déjà cette adresse e-mail.");
        }
        Utilisateur jury = new Utilisateur(email, passwordEncoder.encode(request.motDePasse()), nom);
        jury.setRole(RoleUtilisateur.JURY);
        if (request.tournoiIds() != null) {
            request.tournoiIds().forEach(id -> jury.getTournoisAttribues().add(trouverTournoi(id).getId()));
        }
        return toDto(utilisateurRepository.save(jury));
    }

    /**
     * Supprime un compte jury.
     *
     * @param juryId identifiant du jury
     * @return confirmation
     */
    @Transactional
    public MessageResponseDto supprimer(UUID juryId) {
        utilisateurRepository.delete(trouverJury(juryId));
        return new MessageResponseDto("Compte jury supprimé.");
    }

    /**
     * Attribue un tournoi à un jury.
     *
     * @param juryId    identifiant du jury
     * @param tournoiId identifiant du tournoi
     * @return jury mis à jour
     */
    @Transactional
    public JuryResponseDto attribuerTournoi(UUID juryId, UUID tournoiId) {
        Utilisateur jury = trouverJury(juryId);
        jury.getTournoisAttribues().add(trouverTournoi(tournoiId).getId());
        return toDto(utilisateurRepository.save(jury));
    }

    /**
     * Retire un tournoi à un jury.
     *
     * @param juryId    identifiant du jury
     * @param tournoiId identifiant du tournoi
     * @return jury mis à jour
     */
    @Transactional
    public JuryResponseDto retirerTournoi(UUID juryId, UUID tournoiId) {
        Utilisateur jury = trouverJury(juryId);
        jury.getTournoisAttribues().remove(tournoiId);
        return toDto(utilisateurRepository.save(jury));
    }

    /**
     * Vérifie que le compte connecté peut gérer les équipes d'un tournoi : un administrateur
     * gère tous les tournois, un jury seulement ceux qui lui sont attribués.
     *
     * @param principal compte connecté
     * @param tournoiId tournoi concerné
     * @throws AccessDeniedException si le tournoi n'est pas attribué au jury
     */
    @Transactional(readOnly = true)
    public void verifierGestionTournoi(UserPrincipal principal, UUID tournoiId) {
        if (principal == null || principal.isEnrolementTotpRequis()) {
            throw new AccessDeniedException("Accès refusé.");
        }
        if (principal.getRole() == RoleUtilisateur.ADMIN) {
            return;
        }
        boolean attribue = utilisateurRepository.findById(principal.getId())
                .filter(u -> u.getRole() == RoleUtilisateur.JURY)
                .map(u -> u.getTournoisAttribues().contains(tournoiId))
                .orElse(false);
        if (!attribue) {
            throw new AccessDeniedException("Ce tournoi ne vous est pas attribué.");
        }
    }

    /**
     * Vérifie que le compte connecté est un administrateur.
     *
     * @param principal compte connecté
     * @param message   motif du refus
     * @throws AccessDeniedException sinon
     */
    public void exigerAdministrateur(UserPrincipal principal, String message) {
        if (principal == null || principal.isEnrolementTotpRequis() || principal.getRole() != RoleUtilisateur.ADMIN) {
            throw new AccessDeniedException(message);
        }
    }

    private Utilisateur trouverJury(UUID juryId) {
        return utilisateurRepository.findById(juryId)
                .filter(u -> u.getRole() == RoleUtilisateur.JURY)
                .orElseThrow(() -> new ResourceNotFoundException("Jury introuvable : " + juryId));
    }

    private Tournoi trouverTournoi(UUID tournoiId) {
        return tournoiRepository.findById(tournoiId)
                .orElseThrow(() -> new ResourceNotFoundException("Tournoi introuvable : " + tournoiId));
    }

    private JuryResponseDto toDto(Utilisateur jury) {
        Map<UUID, Tournoi> tournois = tournoiRepository.findAllById(jury.getTournoisAttribues()).stream()
                .collect(Collectors.toMap(Tournoi::getId, Function.identity()));
        return toDto(jury, tournois);
    }

    private static JuryResponseDto toDto(Utilisateur jury, Map<UUID, Tournoi> tournois) {
        List<TournoiAttribueDto> attribues = jury.getTournoisAttribues().stream()
                .map(tournois::get)
                .filter(t -> t != null)
                .map(t -> new TournoiAttribueDto(t.getId(), t.getNom()))
                .sorted(Comparator.comparing(TournoiAttribueDto::nom, String.CASE_INSENSITIVE_ORDER))
                .toList();
        return new JuryResponseDto(jury.getId(), jury.getEmail(), jury.getNom(), jury.isTotpActive(), attribues);
    }
}
