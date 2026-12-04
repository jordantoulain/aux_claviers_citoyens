package fr.cnd.auxclavierscitoyens.features.equipe.repository;

import fr.cnd.auxclavierscitoyens.features.equipe.model.Equipe;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Dépôt JPA des entités {@link Equipe}.
 */
public interface EquipeRepository extends JpaRepository<Equipe, UUID> {

    /**
     * Liste les équipes inscrites à un tournoi.
     *
     * @param tournoiId identifiant du tournoi
     * @return liste des équipes
     */
    List<Equipe> findByTournoiId(UUID tournoiId);

    /**
     * Retourne le classement des équipes d'un tournoi par points décroissants puis par nom.
     *
     * @param tournoiId identifiant du tournoi
     * @return équipes classées
     */
    List<Equipe> findByTournoiIdOrderByPointsDescNomAsc(UUID tournoiId);

    /**
     * Recherche une équipe appartenant à un tournoi précis.
     *
     * @param id        identifiant de l'équipe
     * @param tournoiId identifiant du tournoi
     * @return équipe correspondante si présente
     */
    Optional<Equipe> findByIdAndTournoiId(UUID id, UUID tournoiId);

    /**
     * Compte le nombre d'équipes actuellement inscrites à un tournoi.
     *
     * @param tournoiId identifiant du tournoi
     * @return nombre d'équipes
     */
    long countByTournoiId(UUID tournoiId);
}
