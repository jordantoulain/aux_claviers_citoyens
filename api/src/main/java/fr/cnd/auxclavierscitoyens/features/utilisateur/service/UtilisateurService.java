package fr.cnd.auxclavierscitoyens.features.utilisateur.service;

import fr.cnd.auxclavierscitoyens.common.BusinessRuleException;
import fr.cnd.auxclavierscitoyens.common.DuplicateResourceException;
import fr.cnd.auxclavierscitoyens.features.auth.service.PasswordPolicy;
import fr.cnd.auxclavierscitoyens.features.catalogue.service.CatalogueProviderRegistry;
import fr.cnd.auxclavierscitoyens.common.MessageResponseDto;
import fr.cnd.auxclavierscitoyens.common.ResourceNotFoundException;
import fr.cnd.auxclavierscitoyens.features.utilisateur.dto.UpdatePasswordRequestDto;
import fr.cnd.auxclavierscitoyens.features.utilisateur.dto.UpdateUtilisateurRequestDto;
import fr.cnd.auxclavierscitoyens.features.utilisateur.dto.UtilisateurResponseDto;
import fr.cnd.auxclavierscitoyens.features.utilisateur.model.Utilisateur;
import fr.cnd.auxclavierscitoyens.features.utilisateur.repository.UtilisateurRepository;
import org.springframework.security.access.AccessDeniedException;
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
    private final CatalogueProviderRegistry catalogueProviderRegistry;
    private final PasswordPolicy passwordPolicy;

    /**
     * Initialise le service utilisateur.
     *
     * @param utilisateurRepository dépôt JPA utilisateur
     * @param passwordEncoder       encodeur de mots de passe (Argon2id)
     * @param catalogueProviderRegistry registre des bases de données de jeux
     * @param passwordPolicy        politique de mot de passe (ANSSI)
     */
    public UtilisateurService(
            UtilisateurRepository utilisateurRepository,
            PasswordEncoder passwordEncoder,
            CatalogueProviderRegistry catalogueProviderRegistry,
            PasswordPolicy passwordPolicy) {
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
        this.catalogueProviderRegistry = catalogueProviderRegistry;
        this.passwordPolicy = passwordPolicy;
    }

    /**
     * Retourne les informations d'un utilisateur, uniquement pour lui-même.
     *
     * @param userId      identifiant UUID du compte consulté
     * @param requesterId identifiant UUID de l'utilisateur connecté
     * @return profil public
     * @throws AccessDeniedException si le compte consulté n'est pas celui de l'appelant
     */
    @Transactional(readOnly = true)
    public UtilisateurResponseDto getById(UUID userId, UUID requesterId) {
        assertSelf(userId, requesterId);
        return toResponseDto(findEntityById(userId));
    }

    /**
     * Met à jour l'e-mail et/ou le nom de son propre compte.
     *
     * @param userId      identifiant UUID du compte modifié
     * @param requesterId identifiant UUID de l'utilisateur connecté
     * @param request     champs à modifier
     * @return profil public mis à jour
     * @throws AccessDeniedException si le compte modifié n'est pas celui de l'appelant
     */
    @Transactional
    public UtilisateurResponseDto updateDetails(UUID userId, UUID requesterId, UpdateUtilisateurRequestDto request) {
        assertSelf(userId, requesterId);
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
        if (request.sourceCatalogue() != null) {
            // Refuse une source sans clé API configurée côté serveur
            catalogueProviderRegistry.require(request.sourceCatalogue());
            utilisateur.setSourceCatalogue(request.sourceCatalogue());
        }
        return toResponseDto(utilisateurRepository.save(utilisateur));
    }

    /**
     * Met à jour le mot de passe haché de son propre compte, après vérification du mot de passe actuel.
     *
     * @param userId      identifiant UUID du compte modifié
     * @param requesterId identifiant UUID de l'utilisateur connecté
     * @param request     mot de passe actuel et nouveau mot de passe validé
     * @return confirmation
     * @throws AccessDeniedException si le compte modifié n'est pas celui de l'appelant
     * @throws BusinessRuleException si le mot de passe actuel est incorrect, si le nouveau est
     *                               identique ou s'il ne respecte pas la politique de mot de passe
     */
    @Transactional
    public MessageResponseDto updatePassword(UUID userId, UUID requesterId, UpdatePasswordRequestDto request) {
        assertSelf(userId, requesterId);
        Utilisateur utilisateur = findEntityById(userId);
        if (!passwordEncoder.matches(request.motDePasseActuel(), utilisateur.getMotDePasse())) {
            throw new BusinessRuleException("Le mot de passe actuel est incorrect.");
        }
        if (request.nouveauMotDePasse().equals(request.motDePasseActuel())) {
            throw new BusinessRuleException("Le nouveau mot de passe doit être différent de l'actuel.");
        }
        passwordPolicy.validate(request.nouveauMotDePasse(), utilisateur.getEmail(), utilisateur.getNom());
        utilisateur.setMotDePasse(passwordEncoder.encode(request.nouveauMotDePasse()));
        utilisateurRepository.save(utilisateur);
        return new MessageResponseDto("Mot de passe mis à jour avec succès.");
    }

    private static void assertSelf(UUID userId, UUID requesterId) {
        if (requesterId == null || !requesterId.equals(userId)) {
            throw new AccessDeniedException("Vous ne pouvez accéder qu'à votre propre compte.");
        }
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
        return new UtilisateurResponseDto(
                utilisateur.getId(), utilisateur.getEmail(), utilisateur.getNom(), utilisateur.getSourceCatalogue());
    }
}
