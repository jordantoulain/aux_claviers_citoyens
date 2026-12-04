package fr.cnd.auxclavierscitoyens.features.tournoi.repository;

import fr.cnd.auxclavierscitoyens.features.tournoi.model.Tournoi;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Dépôt JPA des entités {@link Tournoi}.
 */
public interface TournoiRepository extends JpaRepository<Tournoi, UUID> {
}
