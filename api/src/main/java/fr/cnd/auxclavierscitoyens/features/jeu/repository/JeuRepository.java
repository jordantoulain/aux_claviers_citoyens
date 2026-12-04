package fr.cnd.auxclavierscitoyens.features.jeu.repository;

import fr.cnd.auxclavierscitoyens.features.jeu.model.Jeu;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Dépôt JPA des entités {@link Jeu}.
 */
public interface JeuRepository extends JpaRepository<Jeu, UUID> {

    /**
     * Vérifie l'existence d'un titre de jeu.
     *
     * @param titre titre recherché
     * @return {@code true} si déjà présent
     */
    boolean existsByTitreIgnoreCase(String titre);
}
