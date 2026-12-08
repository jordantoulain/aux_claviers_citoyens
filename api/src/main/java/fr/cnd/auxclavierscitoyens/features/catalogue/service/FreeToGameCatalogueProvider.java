package fr.cnd.auxclavierscitoyens.features.catalogue.service;

import fr.cnd.auxclavierscitoyens.common.ResourceNotFoundException;
import fr.cnd.auxclavierscitoyens.features.catalogue.dto.JeuCatalogueDetailDto;
import fr.cnd.auxclavierscitoyens.features.catalogue.dto.JeuCatalogueResultatDto;
import fr.cnd.auxclavierscitoyens.features.catalogue.model.SourceCatalogue;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.text.Normalizer;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Connecteur vers l'API publique FreeToGame (jeux gratuits, aucune clé requise).
 * <p>
 * L'API ne propose pas de recherche par nom : la liste complète ({@code /api/games}) est
 * téléchargée puis mise en cache, et filtrée côté serveur.
 * </p>
 * <ul>
 *     <li>détails : {@code /api/game?id=} — image = {@code thumbnail},
 *     bannière = première capture d'écran ({@code screenshots[0].image})</li>
 * </ul>
 */
@Component
public class FreeToGameCatalogueProvider implements CatalogueProvider {

    private static final Duration CACHE_TTL = Duration.ofHours(6);

    private final RestClient restClient;
    private final String baseUrl;
    private final Clock clock;

    private List<Entree> cache;
    private Instant cacheExpiresAt = Instant.EPOCH;

    /**
     * Initialise le connecteur.
     *
     * @param restClient client HTTP des catalogues
     * @param baseUrl    URL de base de l'API FreeToGame
     */
    public FreeToGameCatalogueProvider(
            @Qualifier("catalogueRestClient") RestClient restClient,
            @Value("${app.catalogue.freetogame.base-url:https://www.freetogame.com/api}") String baseUrl) {
        this(restClient, baseUrl, Clock.systemUTC());
    }

    FreeToGameCatalogueProvider(RestClient restClient, String baseUrl, Clock clock) {
        this.restClient = restClient;
        this.baseUrl = CatalogueSupport.stripTrailingSlash(baseUrl);
        this.clock = clock;
    }

    @Override
    public SourceCatalogue source() {
        return SourceCatalogue.FREETOGAME;
    }

    @Override
    public boolean isConfigured() {
        return true;
    }

    @Override
    public List<JeuCatalogueResultatDto> rechercher(String query) {
        String requete = normaliser(query);
        if (requete.isEmpty()) {
            return List.of();
        }
        String[] termes = requete.split(" ");
        return catalogue().stream()
                .filter(e -> Arrays.stream(termes).allMatch(e.titreNormalise()::contains))
                .sorted(Comparator
                        .comparingInt((Entree e) -> pertinence(e.titreNormalise(), requete))
                        .thenComparingInt(e -> e.resultat().titre().length()))
                .limit(MAX_RESULTATS)
                .map(Entree::resultat)
                .toList();
    }

    @Override
    public JeuCatalogueDetailDto details(String idExterne) {
        CatalogueSupport.requireNumericId(idExterne);
        JsonNode game = CatalogueSupport.call(source(), () -> restClient.get()
                .uri(baseUrl + "/game?id={id}", idExterne)
                .retrieve()
                .onStatus(status -> status.isSameCodeAs(HttpStatus.NOT_FOUND), (req, res) -> {
                    throw new ResourceNotFoundException("Jeu introuvable sur FreeToGame : " + idExterne);
                })
                .body(JsonNode.class));
        if (!game.hasNonNull("id")) {
            throw new ResourceNotFoundException("Jeu introuvable sur FreeToGame : " + idExterne);
        }

        String image = CatalogueSupport.httpsOrNull(game.path("thumbnail").asString(null));
        String banniere = CatalogueSupport.firstHttps(
                game.path("screenshots").path(0).path("image").asString(null),
                image);
        return new JeuCatalogueDetailDto(source(), idExterne, game.path("title").asString(""), image, banniere);
    }

    /**
     * Retourne la liste complète des jeux, rechargée au plus toutes les {@link #CACHE_TTL}.
     */
    private synchronized List<Entree> catalogue() {
        if (cache != null && clock.instant().isBefore(cacheExpiresAt)) {
            return cache;
        }
        JsonNode body = CatalogueSupport.call(source(), () -> restClient.get()
                .uri(baseUrl + "/games")
                .retrieve()
                .body(JsonNode.class));

        List<Entree> entrees = new ArrayList<>();
        for (JsonNode game : body) {
            if (!game.hasNonNull("id") || !game.hasNonNull("title")) {
                continue;
            }
            String titre = game.path("title").asString("");
            entrees.add(new Entree(normaliser(titre), new JeuCatalogueResultatDto(
                    game.path("id").asString(""),
                    titre,
                    CatalogueSupport.httpsOrNull(game.path("thumbnail").asString(null)))));
        }
        cache = List.copyOf(entrees);
        cacheExpiresAt = clock.instant().plus(CACHE_TTL);
        return cache;
    }

    /** 0 = titre identique, 1 = commence par la recherche, 2 = contient les termes. */
    private static int pertinence(String titre, String requete) {
        if (titre.equals(requete)) {
            return 0;
        }
        return titre.startsWith(requete) ? 1 : 2;
    }

    /** Minuscules, sans accents ni ponctuation, espaces simples. */
    static String normaliser(String texte) {
        String sansAccents = Normalizer.normalize(texte, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sansAccents.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
    }

    private record Entree(String titreNormalise, JeuCatalogueResultatDto resultat) {
    }
}
