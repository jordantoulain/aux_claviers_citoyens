package fr.cnd.auxclavierscitoyens.features.jeu.repository;

import fr.cnd.auxclavierscitoyens.features.jeu.model.Evenement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Dépôt JPA des entités {@link Evenement}.
 */
public interface EvenementRepository extends JpaRepository<Evenement, UUID> {

    /**
     * Vérifie l'existence d'un libellé d'évènement.
     *
     * @param libelle libellé recherché
     * @return {@code true} si déjà présent
     */
    boolean existsByLibelleIgnoreCase(String libelle);
}
