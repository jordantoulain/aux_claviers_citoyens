package fr.cnd.auxclavierscitoyens.features.match.repository;

import fr.cnd.auxclavierscitoyens.features.match.model.Participation;
import fr.cnd.auxclavierscitoyens.features.match.model.ParticipationId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Dépôt JPA des entités {@link Participation}.
 */
public interface ParticipationRepository extends JpaRepository<Participation, ParticipationId> {

    /**
     * Recherche la participation d'une équipe dans un match.
     *
     * @param matchId  identifiant du match
     * @param equipeId identifiant de l'équipe
     * @return participation correspondante
     */
    Optional<Participation> findByMatchIdAndEquipeId(UUID matchId, UUID equipeId);
}
