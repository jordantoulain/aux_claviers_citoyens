package fr.cnd.auxclavierscitoyens.features.catalogue.service;

import fr.cnd.auxclavierscitoyens.features.catalogue.dto.JeuCatalogueDetailDto;
import fr.cnd.auxclavierscitoyens.features.catalogue.dto.JeuCatalogueResultatDto;
import fr.cnd.auxclavierscitoyens.features.catalogue.dto.SourceCatalogueDto;
import fr.cnd.auxclavierscitoyens.features.catalogue.model.SourceCatalogue;
import fr.cnd.auxclavierscitoyens.features.utilisateur.service.UtilisateurService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Recherche de jeux dans la base de données publique choisie par l'administrateur connecté.
 */
@Service
public class CatalogueJeuxService {

    private final CatalogueProviderRegistry registry;
    private final UtilisateurService utilisateurService;

    /**
     * Initialise le service.
     *
     * @param registry           registre des connecteurs
     * @param utilisateurService service utilisateur (préférence de source)
     */
    public CatalogueJeuxService(CatalogueProviderRegistry registry, UtilisateurService utilisateurService) {
        this.registry = registry;
        this.utilisateurService = utilisateurService;
    }

    /**
     * @return la liste définie des sources et leur disponibilité
     */
    public List<SourceCatalogueDto> listSources() {
        return registry.listSources();
    }

    /**
     * Recherche des jeux par nom dans la source de l'utilisateur.
     *
     * @param userId identifiant de l'administrateur connecté
     * @param query  texte recherché
     * @return résultats (nom et vignette)
     */
    public List<JeuCatalogueResultatDto> rechercher(UUID userId, String query) {
        return registry.require(sourceOf(userId)).rechercher(query.trim());
    }

    /**
     * Récupère le nom, l'image et la bannière d'un jeu dans la source de l'utilisateur.
     *
     * @param userId    identifiant de l'administrateur connecté
     * @param idExterne identifiant du jeu dans la source
     * @return informations du jeu
     */
    public JeuCatalogueDetailDto details(UUID userId, String idExterne) {
        return registry.require(sourceOf(userId)).details(idExterne);
    }

    private SourceCatalogue sourceOf(UUID userId) {
        return utilisateurService.findEntityById(userId).getSourceCatalogue();
    }
}
