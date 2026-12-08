package fr.cnd.auxclavierscitoyens.features.catalogue.service;

import tools.jackson.databind.JsonNode;
import fr.cnd.auxclavierscitoyens.features.catalogue.dto.JeuCatalogueDetailDto;
import fr.cnd.auxclavierscitoyens.features.catalogue.dto.JeuCatalogueResultatDto;
import fr.cnd.auxclavierscitoyens.features.catalogue.model.CleCatalogue;
import fr.cnd.auxclavierscitoyens.features.catalogue.model.SourceCatalogue;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;

/**
 * Connecteur vers RAWG Video Games Database (clé API gratuite : {@code RAWG_API_KEY}).
 * <ul>
 *     <li>recherche : {@code /games?search=}</li>
 *     <li>détails : {@code /games/{id}} — image = {@code background_image},
 *     bannière = {@code background_image_additional}</li>
 * </ul>
 */
@Component
public class RawgCatalogueProvider implements CatalogueProvider {

    private final RestClient restClient;
    private final String baseUrl;
    private final CatalogueCredentials credentials;

    /**
     * Initialise le connecteur.
     *
     * @param restClient client HTTP des catalogues
     * @param baseUrl    URL de base de l'API RAWG
     * @param credentials clés API (administration ou variables d'environnement)
     */
    public RawgCatalogueProvider(
            @Qualifier("catalogueRestClient") RestClient restClient,
            @Value("${app.catalogue.rawg.base-url:https://api.rawg.io/api}") String baseUrl,
            CatalogueCredentials credentials) {
        this.restClient = restClient;
        this.baseUrl = CatalogueSupport.stripTrailingSlash(baseUrl);
        this.credentials = credentials;
    }

    @Override
    public SourceCatalogue source() {
        return SourceCatalogue.RAWG;
    }

    @Override
    public boolean isConfigured() {
        return !apiKey().isEmpty();
    }

    @Override
    public List<JeuCatalogueResultatDto> rechercher(String query) {
        String apiKey = apiKey();
        JsonNode body = CatalogueSupport.call(source(), () -> restClient.get()
                .uri(baseUrl + "/games?key={key}&search={q}&page_size={size}", apiKey, query, MAX_RESULTATS)
                .retrieve()
                .body(JsonNode.class));

        List<JeuCatalogueResultatDto> resultats = new ArrayList<>();
        for (JsonNode game : body.path("results")) {
            if (resultats.size() >= MAX_RESULTATS) {
                break;
            }
            if (!game.hasNonNull("id")) {
                continue;
            }
            resultats.add(new JeuCatalogueResultatDto(
                    game.path("id").asString(""),
                    game.path("name").asString(""),
                    CatalogueSupport.httpsOrNull(game.path("background_image").asString(null))));
        }
        return resultats;
    }

    @Override
    public JeuCatalogueDetailDto details(String idExterne) {
        CatalogueSupport.requireNumericId(idExterne);
        String apiKey = apiKey();
        JsonNode game = CatalogueSupport.call(source(), () -> restClient.get()
                .uri(baseUrl + "/games/{id}?key={key}", idExterne, apiKey)
                .retrieve()
                .body(JsonNode.class));

        String image = CatalogueSupport.httpsOrNull(game.path("background_image").asString(null));
        String banniere = CatalogueSupport.firstHttps(
                game.path("background_image_additional").asString(null),
                image);
        return new JeuCatalogueDetailDto(source(), idExterne, game.path("name").asString(""), image, banniere);
    }

    private String apiKey() {
        String value = credentials.valeur(CleCatalogue.RAWG_API_KEY);
        return value == null ? "" : value;
    }
}
