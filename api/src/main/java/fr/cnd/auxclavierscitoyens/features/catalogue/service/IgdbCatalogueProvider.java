package fr.cnd.auxclavierscitoyens.features.catalogue.service;

import tools.jackson.databind.JsonNode;
import fr.cnd.auxclavierscitoyens.common.ResourceNotFoundException;
import fr.cnd.auxclavierscitoyens.features.catalogue.dto.JeuCatalogueDetailDto;
import fr.cnd.auxclavierscitoyens.features.catalogue.dto.JeuCatalogueResultatDto;
import fr.cnd.auxclavierscitoyens.features.catalogue.model.SourceCatalogue;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Connecteur vers IGDB (Twitch). Identifiants requis : {@code IGDB_CLIENT_ID} et
 * {@code IGDB_CLIENT_SECRET} (application Twitch Developers).
 * <ul>
 *     <li>jeton : OAuth2 « client credentials » Twitch, mis en cache jusqu'à expiration</li>
 *     <li>image = couverture ({@code t_cover_big}), bannière = artwork ou capture ({@code t_1080p})</li>
 * </ul>
 */
@Component
public class IgdbCatalogueProvider implements CatalogueProvider {

    private static final String IMAGE_BASE = "https://images.igdb.com/igdb/image/upload/";

    private final RestClient restClient;
    private final String baseUrl;
    private final String tokenUrl;
    private final String clientId;
    private final String clientSecret;
    private final Clock clock = Clock.systemUTC();

    private String accessToken;
    private Instant tokenExpiresAt = Instant.EPOCH;

    /**
     * Initialise le connecteur.
     *
     * @param restClient   client HTTP des catalogues
     * @param baseUrl      URL de base de l'API IGDB
     * @param tokenUrl     URL d'émission des jetons Twitch
     * @param clientId     identifiant d'application Twitch (vide si non configuré)
     * @param clientSecret secret d'application Twitch (vide si non configuré)
     */
    public IgdbCatalogueProvider(
            @Qualifier("catalogueRestClient") RestClient restClient,
            @Value("${app.catalogue.igdb.base-url:https://api.igdb.com/v4}") String baseUrl,
            @Value("${app.catalogue.igdb.token-url:https://id.twitch.tv/oauth2/token}") String tokenUrl,
            @Value("${app.catalogue.igdb.client-id:}") String clientId,
            @Value("${app.catalogue.igdb.client-secret:}") String clientSecret) {
        this.restClient = restClient;
        this.baseUrl = CatalogueSupport.stripTrailingSlash(baseUrl);
        this.tokenUrl = tokenUrl;
        this.clientId = clientId == null ? "" : clientId.trim();
        this.clientSecret = clientSecret == null ? "" : clientSecret.trim();
    }

    @Override
    public SourceCatalogue source() {
        return SourceCatalogue.IGDB;
    }

    @Override
    public boolean isConfigured() {
        return !clientId.isEmpty() && !clientSecret.isEmpty();
    }

    @Override
    public List<JeuCatalogueResultatDto> rechercher(String query) {
        String safeQuery = query.replace("\\", " ").replace("\"", " ").trim();
        JsonNode games = queryGames(
                "search \"" + safeQuery + "\"; fields name,cover.image_id; limit " + MAX_RESULTATS + ";");

        List<JeuCatalogueResultatDto> resultats = new ArrayList<>();
        for (JsonNode game : games) {
            if (resultats.size() >= MAX_RESULTATS) {
                break;
            }
            if (!game.hasNonNull("id")) {
                continue;
            }
            resultats.add(new JeuCatalogueResultatDto(
                    game.path("id").asString(""),
                    game.path("name").asString(""),
                    imageUrl("t_thumb", game.path("cover").path("image_id").asString(null))));
        }
        return resultats;
    }

    @Override
    public JeuCatalogueDetailDto details(String idExterne) {
        CatalogueSupport.requireNumericId(idExterne);
        JsonNode games = queryGames(
                "fields name,cover.image_id,artworks.image_id,screenshots.image_id; where id = " + idExterne + ";");
        if (!games.isArray() || games.isEmpty()) {
            throw new ResourceNotFoundException("Jeu introuvable sur IGDB : " + idExterne);
        }
        JsonNode game = games.get(0);
        String image = imageUrl("t_cover_big", game.path("cover").path("image_id").asString(null));
        String banniere = CatalogueSupport.firstHttps(
                imageUrl("t_1080p", game.path("artworks").path(0).path("image_id").asString(null)),
                imageUrl("t_1080p", game.path("screenshots").path(0).path("image_id").asString(null)),
                image);
        return new JeuCatalogueDetailDto(source(), idExterne, game.path("name").asString(""), image, banniere);
    }

    private JsonNode queryGames(String apicalypse) {
        String token = token();
        return CatalogueSupport.call(source(), () -> restClient.post()
                .uri(baseUrl + "/games")
                .header("Client-ID", clientId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.TEXT_PLAIN)
                .body(apicalypse)
                .retrieve()
                .body(JsonNode.class));
    }

    private synchronized String token() {
        if (accessToken != null && clock.instant().isBefore(tokenExpiresAt)) {
            return accessToken;
        }
        JsonNode body = CatalogueSupport.call(source(), () -> restClient.post()
                .uri(tokenUrl + "?client_id={id}&client_secret={secret}&grant_type=client_credentials",
                        clientId, clientSecret)
                .retrieve()
                .body(JsonNode.class));
        accessToken = body.path("access_token").asString("");
        long expiresIn = body.path("expires_in").asLong(3600);
        // Marge de sécurité d'une minute avant l'expiration réelle
        tokenExpiresAt = clock.instant().plusSeconds(Math.max(0, expiresIn - 60));
        return accessToken;
    }

    private static String imageUrl(String size, String imageId) {
        if (imageId == null || imageId.isBlank() || !imageId.matches("^[A-Za-z0-9_]+$")) {
            return null;
        }
        return IMAGE_BASE + size + "/" + imageId + ".jpg";
    }
}
