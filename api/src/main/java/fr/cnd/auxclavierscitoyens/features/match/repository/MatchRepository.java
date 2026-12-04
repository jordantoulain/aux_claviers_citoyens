package fr.cnd.auxclavierscitoyens.features.match.repository;

import fr.cnd.auxclavierscitoyens.features.match.model.Match;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Dépôt JPA des entités {@link Match}.
 */
public interface MatchRepository extends JpaRepository<Match, UUID> {

    /**
     * Liste les matchs d'un tournoi triés par round puis par numéro de match.
     *
     * @param tournoiId identifiant du tournoi
     * @return liste ordonnée des matchs
     */
    List<Match> findByRoundTournoiIdOrderByRoundNumeroAscNumeroAsc(UUID tournoiId);

    /**
     * Recherche un match appartenant à un tournoi donné.
     *
     * @param id        identifiant du match
     * @param tournoiId identifiant du tournoi
     * @return match correspondant
     */
    Optional<Match> findByIdAndRoundTournoiId(UUID id, UUID tournoiId);

    /**
     * Recherche un match appartenant à un round donné.
     *
     * @param id      identifiant du match
     * @param roundId identifiant du round
     * @return match correspondant
     */
    Optional<Match> findByIdAndRoundId(UUID id, UUID roundId);
}
