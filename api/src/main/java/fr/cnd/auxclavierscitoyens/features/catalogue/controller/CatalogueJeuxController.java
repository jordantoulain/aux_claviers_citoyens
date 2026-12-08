package fr.cnd.auxclavierscitoyens.features.catalogue.controller;

import fr.cnd.auxclavierscitoyens.config.OpenApiConfig;
import fr.cnd.auxclavierscitoyens.features.auth.model.UserPrincipal;
import fr.cnd.auxclavierscitoyens.features.catalogue.dto.JeuCatalogueDetailDto;
import fr.cnd.auxclavierscitoyens.features.catalogue.dto.JeuCatalogueResultatDto;
import fr.cnd.auxclavierscitoyens.features.catalogue.dto.SourceCatalogueDto;
import fr.cnd.auxclavierscitoyens.features.catalogue.model.SourceCatalogue;
import fr.cnd.auxclavierscitoyens.features.catalogue.service.CatalogueJeuxService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Recherche de jeux dans des bases de données publiques (réservé aux administrateurs).
 * <p>
 * Les appels passent par le serveur : les clés API ne sont jamais exposées au navigateur.
 */
@RestController
@RequestMapping("/api/catalogue-jeux")
@Tag(name = "Catalogue de jeux", description = "Recherche de jeux dans une base de données publique")
@SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME)
public class CatalogueJeuxController {

    private final CatalogueJeuxService catalogueJeuxService;

    /**
     * Initialise le contrôleur.
     *
     * @param catalogueJeuxService service de catalogue
     */
    public CatalogueJeuxController(CatalogueJeuxService catalogueJeuxService) {
        this.catalogueJeuxService = catalogueJeuxService;
    }

    /**
     * Liste les sources sélectionnables dans les paramètres du compte.
     *
     * @return sources et disponibilité
     */
    @Operation(summary = "List the game database sources")
    @GetMapping("/sources")
    public List<SourceCatalogueDto> listSources() {
        return catalogueJeuxService.listSources();
    }

    /**
     * Recherche des jeux par nom dans la source choisie par l'administrateur, ou dans une autre
     * source disponible (ex. « Voir sur FreeToGame » depuis Steam).
     *
     * @param principal administrateur connecté
     * @param q         texte recherché (2 à 100 caractères)
     * @param source    source à interroger (facultatif, celle du profil par défaut)
     * @return résultats (nom et vignette)
     */
    @Operation(summary = "Search games in the selected public database")
    @GetMapping("/recherche")
    public List<JeuCatalogueResultatDto> rechercher(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam
            @NotBlank(message = "Le texte recherché est obligatoire.")
            @Size(min = 2, max = 100, message = "La recherche doit contenir entre 2 et 100 caractères.")
            String q,
            @RequestParam(required = false) SourceCatalogue source) {
        return catalogueJeuxService.rechercher(principal.getId(), q, source);
    }

    /**
     * Récupère le nom, l'image et la bannière d'un jeu de la source choisie.
     *
     * @param principal administrateur connecté
     * @param idExterne identifiant numérique du jeu dans la source
     * @param source    source du jeu (facultatif, celle du profil par défaut)
     * @return informations du jeu
     */
    @Operation(summary = "Get name, image and banner of a game from the selected public database")
    @GetMapping("/details/{idExterne}")
    public JeuCatalogueDetailDto details(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable
            @Pattern(regexp = "^[0-9]{1,12}$", message = "Identifiant de jeu externe invalide.")
            String idExterne,
            @RequestParam(required = false) SourceCatalogue source) {
        return catalogueJeuxService.details(principal.getId(), idExterne, source);
    }
}
