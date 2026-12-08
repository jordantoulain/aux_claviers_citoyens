package fr.cnd.auxclavierscitoyens.features.catalogue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests d'intégration de la recherche de jeux dans les bases publiques : accès réservé aux
 * administrateurs, choix de la source dans le profil et stockage de la bannière des jeux.
 * Aucune requête n'est envoyée aux API externes.
 */
@SpringBootTest(properties = {
        "app.catalogue.rawg.api-key=",
        "app.catalogue.igdb.client-id=",
        "app.catalogue.igdb.client-secret="
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
class CatalogueJeuxIntegrationTest {

    private static final String ADMIN_EMAIL = "catalogue.admin@example.fr";
    private static final String ADMIN_PASSWORD = "Catalogue2026!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private MockHttpSession adminSession;
    private String adminId;

    @BeforeEach
    void ensureAdmin() throws Exception {
        String credentials = objectMapper.writeValueAsString(
                Map.of("email", ADMIN_EMAIL, "motDePasse", ADMIN_PASSWORD));
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials))
                .andReturn();
        if (result.getResponse().getStatus() != 200) {
            result = mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "email", ADMIN_EMAIL, "motDePasse", ADMIN_PASSWORD, "nom", "Admin"))))
                    .andExpect(status().isCreated())
                    .andReturn();
        }
        adminSession = (MockHttpSession) result.getRequest().getSession(false);
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        adminId = body.path("id").asString();
    }

    @Test
    void catalogueEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/catalogue-jeux/sources")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/catalogue-jeux/recherche").param("q", "dota"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/catalogue-jeux/details/570")).andExpect(status().isUnauthorized());
    }

    @Test
    void sourcesListShowsOnlySteamAvailableWithoutKeys() throws Exception {
        mockMvc.perform(get("/api/catalogue-jeux/sources").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[?(@.code == 'STEAM')].disponible").value(true))
                .andExpect(jsonPath("$[?(@.code == 'FREETOGAME')].disponible").value(true))
                .andExpect(jsonPath("$[?(@.code == 'RAWG')].disponible").value(false))
                .andExpect(jsonPath("$[?(@.code == 'IGDB')].disponible").value(false));
    }

    @Test
    void currentUserExposesSteamAsDefaultSource() throws Exception {
        mockMvc.perform(get("/api/auth/me").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceCatalogue").value("STEAM"));
    }

    @Test
    void selectingUnconfiguredSourceIsRejected() throws Exception {
        mockMvc.perform(put("/api/utilisateurs/{id}", adminId)
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sourceCatalogue\":\"RAWG\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/utilisateurs/{id}", adminId)
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sourceCatalogue\":\"INCONNUE\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/utilisateurs/{id}", adminId)
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sourceCatalogue\":\"FREETOGAME\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceCatalogue").value("FREETOGAME"));

        mockMvc.perform(put("/api/utilisateurs/{id}", adminId)
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sourceCatalogue\":\"STEAM\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceCatalogue").value("STEAM"))
                .andExpect(jsonPath("$.email").value(ADMIN_EMAIL));
    }

    @Test
    void searchParametersAreValidated() throws Exception {
        mockMvc.perform(get("/api/catalogue-jeux/recherche").param("q", "a").session(adminSession))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/catalogue-jeux/details/{id}", "abc").session(adminSession))
                .andExpect(status().isBadRequest());
        // Source alternative : inconnue ou non configurée
        mockMvc.perform(get("/api/catalogue-jeux/recherche").param("q", "valorant").param("source", "INCONNUE")
                        .session(adminSession))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/catalogue-jeux/recherche").param("q", "valorant").param("source", "RAWG")
                        .session(adminSession))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/catalogue-jeux/details/{id}", "570").param("source", "IGDB")
                        .session(adminSession))
                .andExpect(status().isBadRequest());
    }

    @Test
    void gameStoresHttpsBannerAndRejectsInsecureOne() throws Exception {
        mockMvc.perform(post("/api/jeux")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "titre", "Dota 2",
                                "urlImage", "https://cdn.test/570/header.jpg",
                                "urlBanniere", "https://cdn.test/570/page_bg_raw.jpg"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.urlBanniere").value("https://cdn.test/570/page_bg_raw.jpg"));

        mockMvc.perform(get("/api/jeux"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.titre == 'Dota 2')].urlBanniere")
                        .value("https://cdn.test/570/page_bg_raw.jpg"));

        mockMvc.perform(post("/api/jeux")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "titre", "Insecure",
                                "urlImage", "https://cdn.test/i.jpg",
                                "urlBanniere", "http://cdn.test/b.jpg"))))
                .andExpect(status().isBadRequest());
    }
}
