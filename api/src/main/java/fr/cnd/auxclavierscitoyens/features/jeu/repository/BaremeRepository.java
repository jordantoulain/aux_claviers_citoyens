package fr.cnd.auxclavierscitoyens.features.jeu.repository;

import fr.cnd.auxclavierscitoyens.features.jeu.model.Bareme;
import fr.cnd.auxclavierscitoyens.features.jeu.model.BaremeId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * Dépôt JPA des entités {@link Bareme}.
 */
public interface BaremeRepository extends JpaRepository<Bareme, BaremeId> {

    /**
     * Liste les barèmes d'un jeu.
     *
     * @param jeuId identifiant du jeu
     * @return liste des barèmes
     */
    List<Bareme> findByJeuId(UUID jeuId);
}
