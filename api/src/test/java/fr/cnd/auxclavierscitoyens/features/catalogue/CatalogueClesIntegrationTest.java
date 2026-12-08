package fr.cnd.auxclavierscitoyens.features.catalogue;

import fr.cnd.auxclavierscitoyens.features.catalogue.repository.ParametreCatalogueRepository;
import org.junit.jupiter.api.AfterEach;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests d'intégration de la saisie des clés API des bases de jeux depuis l'administration :
 * chiffrement en base, valeur jamais renvoyée, disponibilité de la source et retour aux
 * variables d'environnement après suppression. Aucune requête n'est envoyée aux API externes.
 */
@SpringBootTest(properties = {
        "app.catalogue.rawg.api-key=",
        "app.catalogue.igdb.client-id=",
        "app.catalogue.igdb.client-secret="
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
class CatalogueClesIntegrationTest {

    private static final String ADMIN_EMAIL = "cles.admin@example.fr";
    private static final String ADMIN_PASSWORD = "Catalogue2026!";
    private static final String RAWG_KEY = "rawg-test-key-0123456789abcd";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ParametreCatalogueRepository repository;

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

    @AfterEach
    void cleanKeys() {
        repository.deleteAll();
    }

    @Test
    void keyEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/catalogue-jeux/cles")).andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/catalogue-jeux/cles/RAWG")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valeurs\":{\"apiKey\":\"" + RAWG_KEY + "\"}}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/catalogue-jeux/cles/RAWG")).andExpect(status().isUnauthorized());
    }

    @Test
    void initialStateListsKeyedSourcesWithoutValues() throws Exception {
        mockMvc.perform(get("/api/catalogue-jeux/cles").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saisiePossible").value(true))
                .andExpect(jsonPath("$.sources.length()").value(2))
                .andExpect(jsonPath("$.sources[0].source").value("RAWG"))
                .andExpect(jsonPath("$.sources[0].disponible").value(false))
                .andExpect(jsonPath("$.sources[0].champs[0].champ").value("apiKey"))
                .andExpect(jsonPath("$.sources[0].champs[0].configure").value(false))
                .andExpect(jsonPath("$.sources[1].source").value("IGDB"))
                .andExpect(jsonPath("$.sources[1].champs.length()").value(2));
    }

    @Test
    void savedRawgKeyMakesSourceSelectableAndIsNeverReturned() throws Exception {
        MvcResult saved = mockMvc.perform(put("/api/catalogue-jeux/cles/RAWG")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valeurs\":{\"apiKey\":\"" + RAWG_KEY + "\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sources[0].disponible").value(true))
                .andExpect(jsonPath("$.sources[0].champs[0].configure").value(true))
                .andExpect(jsonPath("$.sources[0].champs[0].origine").value("ADMINISTRATION"))
                .andExpect(jsonPath("$.sources[0].champs[0].apercu", endsWith("abcd")))
                .andReturn();
        assertThat(saved.getResponse().getContentAsString()).doesNotContain(RAWG_KEY);

        // Stockée chiffrée, jamais en clair
        assertThat(repository.findAll()).singleElement()
                .satisfies(p -> assertThat(p.getValeurChiffree()).startsWith("v1:").doesNotContain(RAWG_KEY));

        mockMvc.perform(get("/api/catalogue-jeux/sources").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.code == 'RAWG')].disponible").value(true));

        mockMvc.perform(put("/api/utilisateurs/{id}", adminId)
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sourceCatalogue\":\"RAWG\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceCatalogue").value("RAWG"));
        mockMvc.perform(put("/api/utilisateurs/{id}", adminId)
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sourceCatalogue\":\"STEAM\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/catalogue-jeux/cles/RAWG").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sources[0].champs[0].configure").value(false));
        mockMvc.perform(get("/api/catalogue-jeux/sources").session(adminSession))
                .andExpect(jsonPath("$[?(@.code == 'RAWG')].disponible").value(false));
    }

    @Test
    void igdbNeedsBothCredentialsAndKeepsExistingValueWhenFieldIsBlank() throws Exception {
        mockMvc.perform(put("/api/catalogue-jeux/cles/IGDB")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valeurs\":{\"clientId\":\"igdb-client-id-123456\",\"clientSecret\":\"\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sources[1].disponible").value(false));

        mockMvc.perform(put("/api/catalogue-jeux/cles/IGDB")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valeurs\":{\"clientSecret\":\"igdb-client-secret-7890\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sources[1].disponible").value(true))
                .andExpect(jsonPath("$.sources[1].champs[0].configure").value(true));
    }

    @Test
    void invalidRequestsAreRejected() throws Exception {
        mockMvc.perform(put("/api/catalogue-jeux/cles/STEAM")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valeurs\":{\"apiKey\":\"" + RAWG_KEY + "\"}}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/catalogue-jeux/cles/RAWG")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valeurs\":{\"inconnu\":\"" + RAWG_KEY + "\"}}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/catalogue-jeux/cles/RAWG")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valeurs\":{\"apiKey\":\"cle avec espaces\"}}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/catalogue-jeux/cles/RAWG")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valeurs\":{}}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/catalogue-jeux/cles/INCONNUE")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valeurs\":{\"apiKey\":\"" + RAWG_KEY + "\"}}"))
                .andExpect(status().isBadRequest());
        assertThat(repository.count()).isZero();
    }
}
