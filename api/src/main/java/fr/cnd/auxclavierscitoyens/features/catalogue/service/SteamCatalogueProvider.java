package fr.cnd.auxclavierscitoyens.features.catalogue.service;

import tools.jackson.databind.JsonNode;
import fr.cnd.auxclavierscitoyens.common.ResourceNotFoundException;
import fr.cnd.auxclavierscitoyens.features.catalogue.dto.JeuCatalogueDetailDto;
import fr.cnd.auxclavierscitoyens.features.catalogue.dto.JeuCatalogueResultatDto;
import fr.cnd.auxclavierscitoyens.features.catalogue.model.SourceCatalogue;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;

/**
 * Connecteur vers l'API publique de la boutique Steam (aucune clé requise).
 * <ul>
 *     <li>recherche : {@code /api/storesearch}</li>
 *     <li>détails : {@code /api/appdetails} — image = {@code header_image},
 *     bannière = {@code background_raw}</li>
 * </ul>
 */
@Component
public class SteamCatalogueProvider implements CatalogueProvider {

    private final RestClient restClient;
    private final String baseUrl;

    /**
     * Initialise le connecteur.
     *
     * @param restClient client HTTP des catalogues
     * @param baseUrl    URL de base de la boutique Steam
     */
    public SteamCatalogueProvider(
            @Qualifier("catalogueRestClient") RestClient restClient,
            @Value("${app.catalogue.steam.base-url:https://store.steampowered.com}") String baseUrl) {
        this.restClient = restClient;
        this.baseUrl = CatalogueSupport.stripTrailingSlash(baseUrl);
    }

    @Override
    public SourceCatalogue source() {
        return SourceCatalogue.STEAM;
    }

    @Override
    public boolean isConfigured() {
        return true;
    }

    @Override
    public List<JeuCatalogueResultatDto> rechercher(String query) {
        JsonNode body = CatalogueSupport.call(source(), () -> restClient.get()
                .uri(baseUrl + "/api/storesearch/?term={q}&l=french&cc=FR", query)
                .retrieve()
                .body(JsonNode.class));

        List<JeuCatalogueResultatDto> resultats = new ArrayList<>();
        for (JsonNode item : body.path("items")) {
            if (resultats.size() >= MAX_RESULTATS) {
                break;
            }
            if (!"app".equals(item.path("type").asString("app")) || !item.hasNonNull("id")) {
                continue;
            }
            resultats.add(new JeuCatalogueResultatDto(
                    item.path("id").asString(""),
                    item.path("name").asString(""),
                    CatalogueSupport.httpsOrNull(item.path("tiny_image").asString(null))));
        }
        return resultats;
    }

    @Override
    public JeuCatalogueDetailDto details(String idExterne) {
        CatalogueSupport.requireNumericId(idExterne);
        JsonNode body = CatalogueSupport.call(source(), () -> restClient.get()
                .uri(baseUrl + "/api/appdetails?appids={id}&l=french", idExterne)
                .retrieve()
                .body(JsonNode.class));

        JsonNode entry = body.path(idExterne);
        if (!entry.path("success").asBoolean(false)) {
            throw new ResourceNotFoundException("Jeu introuvable sur Steam : " + idExterne);
        }
        JsonNode data = entry.path("data");
        String image = CatalogueSupport.httpsOrNull(data.path("header_image").asString(null));
        String banniere = CatalogueSupport.firstHttps(
                data.path("background_raw").asString(null),
                data.path("background").asString(null),
                image);
        return new JeuCatalogueDetailDto(source(), idExterne, data.path("name").asString(""), image, banniere);
    }
}
