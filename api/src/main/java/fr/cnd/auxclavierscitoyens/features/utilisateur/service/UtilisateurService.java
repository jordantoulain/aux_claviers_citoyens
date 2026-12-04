package fr.cnd.auxclavierscitoyens.features.utilisateur.service;

import fr.cnd.auxclavierscitoyens.common.DuplicateResourceException;
import fr.cnd.auxclavierscitoyens.common.MessageResponseDto;
import fr.cnd.auxclavierscitoyens.common.ResourceNotFoundException;
import fr.cnd.auxclavierscitoyens.features.utilisateur.dto.UpdatePasswordRequestDto;
import fr.cnd.auxclavierscitoyens.features.utilisateur.dto.UpdateUtilisateurRequestDto;
import fr.cnd.auxclavierscitoyens.features.utilisateur.dto.UtilisateurResponseDto;
import fr.cnd.auxclavierscitoyens.features.utilisateur.model.Utilisateur;
import fr.cnd.auxclavierscitoyens.features.utilisateur.repository.UtilisateurRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Service métier de gestion des comptes utilisateurs.
 */
@Service
public class UtilisateurService {

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Initialise le service utilisateur.
     *
     * @param utilisateurRepository dépôt JPA utilisateur
     * @param passwordEncoder       encodeur BCrypt
     */
    public UtilisateurService(UtilisateurRepository utilisateurRepository, PasswordEncoder passwordEncoder) {
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Retourne les informations publiques d'un utilisateur.
     *
     * @param userId identifiant UUID
     * @return profil public
     */
    @Transactional(readOnly = true)
    public UtilisateurResponseDto getById(UUID userId) {
        return toResponseDto(findEntityById(userId));
    }

    /**
     * Met à jour l'e-mail et/ou le nom d'un utilisateur.
     *
     * @param userId  identifiant UUID
     * @param request champs à modifier
     * @return profil public mis à jour
     */
    @Transactional
    public UtilisateurResponseDto updateDetails(UUID userId, UpdateUtilisateurRequestDto request) {
        Utilisateur utilisateur = findEntityById(userId);
        if (request.email() != null && !request.email().isBlank()) {
            String normalized = request.email().trim().toLowerCase();
            if (!normalized.equalsIgnoreCase(utilisateur.getEmail())
                    && utilisateurRepository.existsByEmailIgnoreCase(normalized)) {
                throw new DuplicateResourceException("Un compte utilise déjà cette adresse e-mail.");
            }
            utilisateur.setEmail(normalized);
        }
        if (request.nom() != null) {
            utilisateur.setNom(request.nom().isBlank() ? null : request.nom().trim());
        }
        return toResponseDto(utilisateurRepository.save(utilisateur));
    }

    /**
     * Met à jour le mot de passe haché d'un utilisateur.
     *
     * @param userId  identifiant UUID
     * @param request nouveau mot de passe validé
     * @return confirmation
     */
    @Transactional
    public MessageResponseDto updatePassword(UUID userId, UpdatePasswordRequestDto request) {
        Utilisateur utilisateur = findEntityById(userId);
        utilisateur.setMotDePasse(passwordEncoder.encode(request.nouveauMotDePasse()));
        utilisateurRepository.save(utilisateur);
        return new MessageResponseDto("Mot de passe mis à jour avec succès.");
    }

    /**
     * Charge l'entité {@link Utilisateur} ou lève une exception si absente.
     *
     * @param userId identifiant UUID
     * @return entité trouvée
     */
    @Transactional(readOnly = true)
    public Utilisateur findEntityById(UUID userId) {
        return utilisateurRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable : " + userId));
    }

    /**
     * Convertit une entité {@link Utilisateur} en DTO public.
     *
     * @param utilisateur entité source
     * @return DTO sans mot de passe
     */
    public UtilisateurResponseDto toResponseDto(Utilisateur utilisateur) {
        return new UtilisateurResponseDto(utilisateur.getId(), utilisateur.getEmail(), utilisateur.getNom());
    }
}
