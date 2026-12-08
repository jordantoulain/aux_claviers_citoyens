package fr.cnd.auxclavierscitoyens.features.utilisateur.repository;

import fr.cnd.auxclavierscitoyens.features.utilisateur.model.RoleUtilisateur;
import fr.cnd.auxclavierscitoyens.features.utilisateur.model.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Dépôt JPA des entités {@link Utilisateur}.
 */
public interface UtilisateurRepository extends JpaRepository<Utilisateur, UUID> {

    /**
     * Recherche un utilisateur par e-mail sans tenir compte de la casse.
     *
     * @param email e-mail recherché
     * @return utilisateur correspondant
     */
    Optional<Utilisateur> findByEmailIgnoreCase(String email);

    /**
     * Indique si un compte utilise déjà cet e-mail.
     *
     * @param email e-mail à tester
     * @return {@code true} si existant
     */
    boolean existsByEmailIgnoreCase(String email);

    /**
     * Liste les comptes d'un rôle.
     *
     * @param role rôle recherché
     * @return comptes triés par e-mail
     */
    List<Utilisateur> findByRoleOrderByEmailAsc(RoleUtilisateur role);
}
