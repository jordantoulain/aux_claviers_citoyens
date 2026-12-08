package fr.cnd.auxclavierscitoyens.features.catalogue.repository;

import fr.cnd.auxclavierscitoyens.features.catalogue.model.ParametreCatalogue;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Accès aux clés API des catalogues de jeux enregistrées en base.
 */
public interface ParametreCatalogueRepository extends JpaRepository<ParametreCatalogue, String> {
}
