package fr.cnd.auxclavierscitoyens.features.round.repository;

import fr.cnd.auxclavierscitoyens.features.round.model.Round;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Dépôt JPA des entités {@link Round}.
 */
public interface RoundRepository extends JpaRepository<Round, UUID> {

    /**
     * Liste les rounds d'un tournoi triés par numéro croissant.
     *
     * @param tournoiId identifiant du tournoi
     * @return liste ordonnée des rounds
     */
    List<Round> findByTournoiIdOrderByNumeroAsc(UUID tournoiId);

    /**
     * Recherche un round rattaché à un tournoi donné.
     *
     * @param id        identifiant du round
     * @param tournoiId identifiant du tournoi
     * @return round correspondant s'il existe
     */
    Optional<Round> findByIdAndTournoiId(UUID id, UUID tournoiId);
}
