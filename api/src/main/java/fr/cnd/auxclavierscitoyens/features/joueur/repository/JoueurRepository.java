package fr.cnd.auxclavierscitoyens.features.joueur.repository;

import fr.cnd.auxclavierscitoyens.features.joueur.model.Joueur;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Dépôt JPA des entités {@link Joueur}.
 */
public interface JoueurRepository extends JpaRepository<Joueur, UUID> {

    /**
     * Vérifie si un pseudonyme est déjà attribué.
     *
     * @param tagname pseudonyme à vérifier
     * @return {@code true} s'il existe déjà
     */
    boolean existsByTagnameIgnoreCase(String tagname);
}
