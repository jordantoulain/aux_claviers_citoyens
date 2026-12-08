package fr.cnd.auxclavierscitoyens.features.catalogue.controller;

import fr.cnd.auxclavierscitoyens.config.OpenApiConfig;
import fr.cnd.auxclavierscitoyens.features.catalogue.dto.ClesApiCatalogueDto;
import fr.cnd.auxclavierscitoyens.features.catalogue.dto.EnregistrerClesApiRequestDto;
import fr.cnd.auxclavierscitoyens.features.catalogue.model.SourceCatalogue;
import fr.cnd.auxclavierscitoyens.features.catalogue.service.CatalogueCredentialsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Gestion des clés API des bases de données de jeux depuis l'administration (réservé aux administrateurs).
 * <p>
 * Les clés sont chiffrées en base et ne sont jamais renvoyées : seul un aperçu masqué est exposé.
 */
@RestController
@RequestMapping("/api/catalogue-jeux/cles")
@Tag(name = "Catalogue de jeux", description = "Recherche de jeux dans une base de données publique")
@SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME)
public class CatalogueClesController {

    private final CatalogueCredentialsService credentialsService;

    /**
     * Initialise le contrôleur.
     *
     * @param credentialsService service des clés API
     */
    public CatalogueClesController(CatalogueCredentialsService credentialsService) {
        this.credentialsService = credentialsService;
    }

    /**
     * @return état des clés de chaque source (configurée, origine, aperçu masqué)
     */
    @Operation(summary = "Get the API key status of the game database sources")
    @GetMapping
    public ClesApiCatalogueDto etat() {
        return new ClesApiCatalogueDto(credentialsService.saisiePossible(), credentialsService.etat());
    }

    /**
     * Enregistre les clés d'une source.
     *
     * @param source  source concernée
     * @param request nouvelles valeurs (un champ vide conserve la valeur actuelle)
     * @return état mis à jour
     */
    @Operation(summary = "Save the API keys of a game database source")
    @PutMapping("/{source}")
    public ClesApiCatalogueDto enregistrer(@PathVariable SourceCatalogue source,
                                           @Valid @RequestBody EnregistrerClesApiRequestDto request) {
        credentialsService.enregistrer(source, request.valeurs());
        return etat();
    }

    /**
     * Supprime les clés saisies pour une source (les variables d'environnement s'appliquent à nouveau).
     *
     * @param source source concernée
     * @return état mis à jour
     */
    @Operation(summary = "Delete the API keys of a game database source")
    @DeleteMapping("/{source}")
    public ClesApiCatalogueDto supprimer(@PathVariable SourceCatalogue source) {
        credentialsService.supprimer(source);
        return etat();
    }
}
