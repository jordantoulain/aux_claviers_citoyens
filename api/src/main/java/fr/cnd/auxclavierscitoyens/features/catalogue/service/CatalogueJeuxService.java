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
     * Recherche des jeux par nom dans la source demandée, ou à défaut celle de l'utilisateur.
     *
     * @param userId identifiant de l'administrateur connecté
     * @param query  texte recherché
     * @param source source à interroger ({@code null} : source du profil)
     * @return résultats (nom et vignette)
     */
    public List<JeuCatalogueResultatDto> rechercher(UUID userId, String query, SourceCatalogue source) {
        return registry.require(source != null ? source : sourceOf(userId)).rechercher(query.trim());
    }

    /**
     * Récupère le nom, l'image et la bannière d'un jeu dans la source demandée, ou à défaut
     * celle de l'utilisateur.
     *
     * @param userId    identifiant de l'administrateur connecté
     * @param idExterne identifiant du jeu dans la source
     * @param source    source du jeu ({@code null} : source du profil)
     * @return informations du jeu
     */
    public JeuCatalogueDetailDto details(UUID userId, String idExterne, SourceCatalogue source) {
        return registry.require(source != null ? source : sourceOf(userId)).details(idExterne);
    }

    private SourceCatalogue sourceOf(UUID userId) {
        return utilisateurService.findEntityById(userId).getSourceCatalogue();
    }
}
