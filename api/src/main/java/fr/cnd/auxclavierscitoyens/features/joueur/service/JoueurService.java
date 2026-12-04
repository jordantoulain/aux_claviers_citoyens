package fr.cnd.auxclavierscitoyens.features.joueur.service;

import fr.cnd.auxclavierscitoyens.common.DuplicateResourceException;
import fr.cnd.auxclavierscitoyens.common.MessageResponseDto;
import fr.cnd.auxclavierscitoyens.common.ResourceNotFoundException;
import fr.cnd.auxclavierscitoyens.features.equipe.model.Equipe;
import fr.cnd.auxclavierscitoyens.features.joueur.dto.CreateJoueurRequestDto;
import fr.cnd.auxclavierscitoyens.features.joueur.dto.JoueurResponseDto;
import fr.cnd.auxclavierscitoyens.features.joueur.dto.UpdateJoueurRequestDto;
import fr.cnd.auxclavierscitoyens.features.joueur.model.Joueur;
import fr.cnd.auxclavierscitoyens.features.joueur.repository.JoueurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Service métier de gestion des joueurs.
 */
@Service
public class JoueurService {

    private final JoueurRepository joueurRepository;

    /**
     * Initialise le service.
     *
     * @param joueurRepository dépôt JPA joueur
     */
    public JoueurService(JoueurRepository joueurRepository) {
        this.joueurRepository = joueurRepository;
    }

    /**
     * Liste tous les joueurs enregistrés.
     *
     * @return liste des joueurs
     */
    @Transactional(readOnly = true)
    public List<JoueurResponseDto> listPlayers() {
        return joueurRepository.findAll().stream().map(this::toResponseDto).toList();
    }

    /**
     * Crée un nouveau joueur.
     *
     * @param request données du joueur
     * @return joueur créé
     */
    @Transactional
    public JoueurResponseDto createPlayer(CreateJoueurRequestDto request) {
        String tagname = request.tagname().trim();
        if (joueurRepository.existsByTagnameIgnoreCase(tagname)) {
            throw new DuplicateResourceException("Un joueur utilise déjà le tagname : " + tagname);
        }
        String urlAvatar = request.urlAvatar() == null || request.urlAvatar().isBlank()
                ? null
                : request.urlAvatar().trim();
        return toResponseDto(joueurRepository.save(new Joueur(tagname, urlAvatar)));
    }

    /**
     * Retourne les détails d'un joueur.
     *
     * @param joueurId identifiant UUID
     * @return joueur trouvé
     */
    @Transactional(readOnly = true)
    public JoueurResponseDto getPlayer(UUID joueurId) {
        return toResponseDto(findEntityById(joueurId));
    }

    /**
     * Met à jour les données d'un joueur.
     *
     * @param joueurId identifiant UUID
     * @param request  champs à modifier
     * @return joueur mis à jour
     */
    @Transactional
    public JoueurResponseDto updatePlayer(UUID joueurId, UpdateJoueurRequestDto request) {
        Joueur joueur = findEntityById(joueurId);
        if (request.tagname() != null && !request.tagname().isBlank()) {
            String tagname = request.tagname().trim();
            if (!tagname.equalsIgnoreCase(joueur.getTagname())
                    && joueurRepository.existsByTagnameIgnoreCase(tagname)) {
                throw new DuplicateResourceException("Un joueur utilise déjà le tagname : " + tagname);
            }
            joueur.setTagname(tagname);
        }
        if (request.urlAvatar() != null) {
            joueur.setUrlAvatar(request.urlAvatar().isBlank() ? null : request.urlAvatar().trim());
        }
        return toResponseDto(joueurRepository.save(joueur));
    }

    /**
     * Supprime définitivement un joueur après l'avoir dissocié de ses équipes.
     *
     * @param joueurId identifiant UUID
     * @return message de confirmation
     */
    @Transactional
    public MessageResponseDto deletePlayer(UUID joueurId) {
        Joueur joueur = findEntityById(joueurId);
        for (Equipe equipe : List.copyOf(joueur.getEquipes())) {
            equipe.retirerJoueur(joueur);
        }
        joueurRepository.delete(joueur);
        return new MessageResponseDto("Joueur supprimé avec succès.");
    }

    /**
     * Charge un joueur ou lève {@link ResourceNotFoundException}.
     *
     * @param joueurId identifiant UUID
     * @return entité {@link Joueur}
     */
    @Transactional(readOnly = true)
    public Joueur findEntityById(UUID joueurId) {
        return joueurRepository.findById(joueurId)
                .orElseThrow(() -> new ResourceNotFoundException("Joueur introuvable : " + joueurId));
    }

    /**
     * Convertit un {@link Joueur} en DTO.
     *
     * @param joueur entité source
     * @return DTO public
     */
    public JoueurResponseDto toResponseDto(Joueur joueur) {
        return new JoueurResponseDto(joueur.getId(), joueur.getTagname(), joueur.getUrlAvatar());
    }
}
