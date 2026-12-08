package fr.cnd.auxclavierscitoyens.features.catalogue;

import fr.cnd.auxclavierscitoyens.common.BusinessRuleException;
import fr.cnd.auxclavierscitoyens.common.ExternalServiceException;
import fr.cnd.auxclavierscitoyens.common.ResourceNotFoundException;
import fr.cnd.auxclavierscitoyens.features.catalogue.dto.JeuCatalogueDetailDto;
import fr.cnd.auxclavierscitoyens.features.catalogue.dto.JeuCatalogueResultatDto;
import fr.cnd.auxclavierscitoyens.features.catalogue.model.CleCatalogue;
import fr.cnd.auxclavierscitoyens.features.catalogue.model.SourceCatalogue;
import fr.cnd.auxclavierscitoyens.features.catalogue.service.FreeToGameCatalogueProvider;
import fr.cnd.auxclavierscitoyens.features.catalogue.service.IgdbCatalogueProvider;
import fr.cnd.auxclavierscitoyens.features.catalogue.service.RawgCatalogueProvider;
import fr.cnd.auxclavierscitoyens.features.catalogue.service.SteamCatalogueProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Tests unitaires des connecteurs aux bases de données publiques de jeux vidéo,
 * avec un serveur HTTP simulé (aucun appel réseau réel).
 */
class CatalogueProvidersTest {

    private MockRestServiceServer server;
    private RestClient restClient;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        restClient = builder.build();
    }

    @Test
    void steamSearchKeepsOnlyAppsWithHttpsThumbnails() {
        SteamCatalogueProvider steam = new SteamCatalogueProvider(restClient, "https://steam.test");
        server.expect(requestTo(startsWith("https://steam.test/api/storesearch/?term=counter")))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {"total":3,"items":[
                          {"type":"app","name":"Counter-Strike 2","id":730,"tiny_image":"https://cdn.test/730.jpg"},
                          {"type":"sub","name":"Pack","id":1},
                          {"type":"app","name":"Counter-Strike","id":10,"tiny_image":"http://insecure.test/10.jpg"}
                        ]}""", MediaType.APPLICATION_JSON));

        List<JeuCatalogueResultatDto> resultats = steam.rechercher("counter strike");

        server.verify();
        assertThat(resultats).containsExactly(
                new JeuCatalogueResultatDto("730", "Counter-Strike 2", "https://cdn.test/730.jpg"),
                new JeuCatalogueResultatDto("10", "Counter-Strike", null));
    }

    @Test
    void steamDetailsReturnNameImageAndBanner() {
        SteamCatalogueProvider steam = new SteamCatalogueProvider(restClient, "https://steam.test");
        server.expect(requestTo("https://steam.test/api/appdetails?appids=570&l=french"))
                .andRespond(withSuccess("""
                        {"570":{"success":true,"data":{
                          "name":"Dota 2",
                          "header_image":"https://cdn.test/570/header.jpg",
                          "background_raw":"https://cdn.test/570/page_bg_raw.jpg"
                        }}}""", MediaType.APPLICATION_JSON));

        JeuCatalogueDetailDto detail = steam.details("570");

        assertThat(detail).isEqualTo(new JeuCatalogueDetailDto(SourceCatalogue.STEAM, "570", "Dota 2",
                "https://cdn.test/570/header.jpg", "https://cdn.test/570/page_bg_raw.jpg"));
    }

    @Test
    void steamUnknownGameIsNotFound() {
        SteamCatalogueProvider steam = new SteamCatalogueProvider(restClient, "https://steam.test");
        server.expect(requestTo("https://steam.test/api/appdetails?appids=1&l=french"))
                .andRespond(withSuccess("{\"1\":{\"success\":false}}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> steam.details("1")).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void nonNumericIdIsRejectedBeforeAnyCall() {
        SteamCatalogueProvider steam = new SteamCatalogueProvider(restClient, "https://steam.test");

        assertThatThrownBy(() -> steam.details("570&cc=US")).isInstanceOf(BusinessRuleException.class);
        server.verify();
    }

    @Test
    void upstreamFailureBecomesExternalServiceException() {
        SteamCatalogueProvider steam = new SteamCatalogueProvider(restClient, "https://steam.test");
        server.expect(requestTo(startsWith("https://steam.test/api/storesearch/")))
                .andRespond(withServerError());

        assertThatThrownBy(() -> steam.rechercher("dota")).isInstanceOf(ExternalServiceException.class);
    }

    @Test
    void rawgRequiresKeyAndMapsAdditionalBackgroundAsBanner() {
        assertThat(new RawgCatalogueProvider(restClient, "https://rawg.test", cle -> "").isConfigured()).isFalse();

        RawgCatalogueProvider rawg = new RawgCatalogueProvider(restClient, "https://rawg.test", cle -> "secret");
        assertThat(rawg.isConfigured()).isTrue();
        server.expect(requestTo("https://rawg.test/games/3498?key=secret"))
                .andRespond(withSuccess("""
                        {"id":3498,"name":"Grand Theft Auto V",
                         "background_image":"https://media.test/gta.jpg",
                         "background_image_additional":"https://media.test/gta-bg.jpg"}""",
                        MediaType.APPLICATION_JSON));

        JeuCatalogueDetailDto detail = rawg.details("3498");

        assertThat(detail.titre()).isEqualTo("Grand Theft Auto V");
        assertThat(detail.urlImage()).isEqualTo("https://media.test/gta.jpg");
        assertThat(detail.urlBanniere()).isEqualTo("https://media.test/gta-bg.jpg");
    }

    @Test
    void rawgSearchMapsResults() {
        RawgCatalogueProvider rawg = new RawgCatalogueProvider(restClient, "https://rawg.test", cle -> "secret");
        server.expect(requestTo(startsWith("https://rawg.test/games?key=secret&search=zelda")))
                .andRespond(withSuccess("""
                        {"results":[{"id":22511,"name":"The Legend of Zelda","background_image":"https://media.test/z.jpg"}]}""",
                        MediaType.APPLICATION_JSON));

        assertThat(rawg.rechercher("zelda")).containsExactly(
                new JeuCatalogueResultatDto("22511", "The Legend of Zelda", "https://media.test/z.jpg"));
    }

    @Test
    void freeToGameFiltersCachedListIgnoringCaseAndAccents() {
        FreeToGameCatalogueProvider f2g = new FreeToGameCatalogueProvider(restClient, "https://f2g.test/api");
        // Un seul appel attendu : la liste est mise en cache entre deux recherches.
        server.expect(requestTo("https://f2g.test/api/games"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        [
                          {"id":452,"title":"Call of Duty: Warzone","thumbnail":"https://f2g.test/g/452/thumbnail.jpg"},
                          {"id":540,"title":"Overwatch","thumbnail":"https://f2g.test/g/540/thumbnail.jpg"},
                          {"id":11,"title":"Neverwinter","thumbnail":"http://insecure.test/11.jpg"},
                          {"id":12,"title":"Pokémon Unite","thumbnail":"https://f2g.test/g/12/thumbnail.jpg"}
                        ]""", MediaType.APPLICATION_JSON));

        List<JeuCatalogueResultatDto> warzone = f2g.rechercher("duty WARZONE");
        List<JeuCatalogueResultatDto> pokemon = f2g.rechercher("pokemon");
        List<JeuCatalogueResultatDto> ponctuation = f2g.rechercher("!!");

        server.verify();
        assertThat(warzone).containsExactly(new JeuCatalogueResultatDto("452", "Call of Duty: Warzone",
                "https://f2g.test/g/452/thumbnail.jpg"));
        assertThat(pokemon).extracting(JeuCatalogueResultatDto::idExterne).containsExactly("12");
        assertThat(ponctuation).isEmpty();
    }

    @Test
    void freeToGameRanksTitlesStartingWithQueryFirst() {
        FreeToGameCatalogueProvider f2g = new FreeToGameCatalogueProvider(restClient, "https://f2g.test/api");
        server.expect(requestTo("https://f2g.test/api/games"))
                .andRespond(withSuccess("""
                        [{"id":1,"title":"Neverwinter"},{"id":2,"title":"Winter Games"}]""",
                        MediaType.APPLICATION_JSON));

        assertThat(f2g.rechercher("winter")).extracting(JeuCatalogueResultatDto::idExterne)
                .containsExactly("2", "1");
    }

    @Test
    void freeToGameDetailsUseFirstScreenshotAsBanner() {
        FreeToGameCatalogueProvider f2g = new FreeToGameCatalogueProvider(restClient, "https://f2g.test/api");
        server.expect(requestTo("https://f2g.test/api/game?id=452"))
                .andRespond(withSuccess("""
                        {"id":452,"title":"Call of Duty: Warzone",
                         "thumbnail":"https://f2g.test/g/452/thumbnail.jpg",
                         "screenshots":[{"id":1124,"image":"https://f2g.test/g/452/Warzone-1.jpg"}]}""",
                        MediaType.APPLICATION_JSON));

        JeuCatalogueDetailDto detail = f2g.details("452");

        assertThat(detail).isEqualTo(new JeuCatalogueDetailDto(SourceCatalogue.FREETOGAME, "452",
                "Call of Duty: Warzone", "https://f2g.test/g/452/thumbnail.jpg",
                "https://f2g.test/g/452/Warzone-1.jpg"));
    }

    @Test
    void freeToGameUnknownGameIsNotFound() {
        FreeToGameCatalogueProvider f2g = new FreeToGameCatalogueProvider(restClient, "https://f2g.test/api");
        server.expect(requestTo("https://f2g.test/api/game?id=999999"))
                .andRespond(withResourceNotFound());

        assertThatThrownBy(() -> f2g.details("999999")).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void igdbFetchesTokenOnceAndBuildsImageUrls() {
        IgdbCatalogueProvider igdb = new IgdbCatalogueProvider(restClient, "https://igdb.test/v4",
                "https://auth.test/token",
                cle -> cle == CleCatalogue.IGDB_CLIENT_ID ? "client" : "secret");
        server.expect(requestTo(startsWith("https://auth.test/token?client_id=client")))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"access_token\":\"tok\",\"expires_in\":5000}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://igdb.test/v4/games"))
                .andExpect(header("Client-ID", "client"))
                .andExpect(header("Authorization", "Bearer tok"))
                .andExpect(content().string(containsString("search \"halo\";")))
                .andRespond(withSuccess("""
                        [{"id":740,"name":"Halo","cover":{"image_id":"co1abc"}}]""", MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://igdb.test/v4/games"))
                .andExpect(header("Authorization", "Bearer tok"))
                .andExpect(content().string(containsString("where id = 740;")))
                .andRespond(withSuccess("""
                        [{"id":740,"name":"Halo","cover":{"image_id":"co1abc"},
                          "artworks":[{"image_id":"ar9xyz"}]}]""", MediaType.APPLICATION_JSON));

        List<JeuCatalogueResultatDto> resultats = igdb.rechercher("halo \"\\");
        JeuCatalogueDetailDto detail = igdb.details("740");

        server.verify();
        assertThat(resultats).containsExactly(new JeuCatalogueResultatDto("740", "Halo",
                "https://images.igdb.com/igdb/image/upload/t_thumb/co1abc.jpg"));
        assertThat(detail.urlImage()).isEqualTo("https://images.igdb.com/igdb/image/upload/t_cover_big/co1abc.jpg");
        assertThat(detail.urlBanniere()).isEqualTo("https://images.igdb.com/igdb/image/upload/t_1080p/ar9xyz.jpg");
    }
}
