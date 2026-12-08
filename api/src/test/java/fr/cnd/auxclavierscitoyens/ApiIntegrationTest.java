package fr.cnd.auxclavierscitoyens;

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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests d'intégration complets couvrant la sécurité par session, le contrat d'API et OpenAPI.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
class ApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void publicReadShouldWorkAndInitializeSessionWhileMutationsRequireAuth() throws Exception {
        MvcResult publicGet = mockMvc.perform(get("/api/tournois"))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(publicGet.getRequest().getSession(false)).isNotNull();

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/jeux")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titre\":\"Valorant\",\"urlImage\":\"https://example.com/val.jpg\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void openApiDocumentationShouldBePubliclyAccessible() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Aux Claviers Citoyens")))
                .andExpect(content().string(containsString("/api/tournois")));
    }

    @Test
    void fullAuthAndTournamentWorkflowShouldSucceed() throws Exception {
        // 1. Register & session persistence
        MvcResult registerResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "admin.cnd@example.fr",
                                  "motDePasse": "SecretPass2026!",
                                  "nom": "Admin CND"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("admin.cnd@example.fr"))
                .andExpect(jsonPath("$.motDePasse").doesNotExist())
                .andReturn();

        MockHttpSession session = (MockHttpSession) registerResult.getRequest().getSession(false);
        assertThat(session).isNotNull();
        String userId = objectMapper.readTree(registerResult.getResponse().getContentAsString()).get("id").asText();

        // 2. Get current user & update user details + password
        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId));

        mockMvc.perform(put("/api/utilisateurs/{userId}", userId)
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Commandant CND\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Commandant CND"));

        mockMvc.perform(patch("/api/utilisateurs/{userId}/password", userId)
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motDePasseActuel\":\"SecretPass2026!\",\"nouveauMotDePasse\":\"NewSecret2026!\"}"))
                .andExpect(status().isOk());

        // 3. Logout & re-login with new password
        mockMvc.perform(post("/api/auth/logout").session(session))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin.cnd@example.fr\",\"motDePasse\":\"SecretPass2026!\"}"))
                .andExpect(status().isUnauthorized());

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin.cnd@example.fr\",\"motDePasse\":\"NewSecret2026!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Commandant CND"))
                .andReturn();
        MockHttpSession authSession = (MockHttpSession) loginResult.getRequest().getSession(false);

        // 4. Create game, event & bareme
        MvcResult jeuRes = mockMvc.perform(post("/api/jeux")
                        .session(authSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titre\":\"Rocket League\",\"urlImage\":\"https://example.com/rl.jpg\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String jeuId = readId(jeuRes);

        MvcResult evRes = mockMvc.perform(post("/api/evenements")
                        .session(authSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"libelle\":\"Victoire\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String evenementId = readId(evRes);

        mockMvc.perform(put("/api/jeux/{jeuId}/baremes/{evenementId}", jeuId, evenementId)
                        .session(authSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"points\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.points").value(3));

        // 5. Create tournament with dd/MM/yyyy dates
        MvcResult tournoiRes = mockMvc.perform(post("/api/tournois")
                        .session(authSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nom": "Tournoi Printemps CND",
                                  "jeuId": "%s",
                                  "nbEquipes": 4,
                                  "statut": true,
                                  "dateDebut": "07/04/2026",
                                  "dateFin": "08/04/2026"
                                }
                                """.formatted(jeuId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.dateDebut").value("07/04/2026"))
                .andReturn();
        String tournoiId = readId(tournoiRes);

        // 6. Create 2 teams & players
        String equipe1Id = readId(mockMvc.perform(post("/api/tournois/{tournoiId}/equipes", tournoiId)
                        .session(authSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Alpha\",\"urlImage\":\"https://example.com/a.png\"}"))
                .andExpect(status().isCreated())
                .andReturn());

        String equipe2Id = readId(mockMvc.perform(post("/api/tournois/{tournoiId}/equipes", tournoiId)
                        .session(authSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Bravo\",\"urlImage\":\"https://example.com/b.png\"}"))
                .andExpect(status().isCreated())
                .andReturn());

        String joueurId = readId(mockMvc.perform(post("/api/joueurs")
                        .session(authSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tagname\":\"Hawk01\",\"urlAvatar\":\"https://example.com/j1.png\"}"))
                .andExpect(status().isCreated())
                .andReturn());

        mockMvc.perform(post("/api/tournois/{t}/equipes/{e}/joueurs/{j}", tournoiId, equipe1Id, joueurId)
                        .session(authSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.joueurs", hasSize(1)));

        // Duplicate team name in same tournament -> 409 Conflict
        mockMvc.perform(post("/api/tournois/{tournoiId}/equipes", tournoiId)
                        .session(authSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"alpha\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/api/tournois/{tournoiId}/equipes/{equipeId}", tournoiId, equipe2Id)
                        .session(authSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"ALPHA\"}"))
                .andExpect(status().isConflict());

        // Player already in a team of the same tournament -> 400 Bad Request
        mockMvc.perform(post("/api/tournois/{t}/equipes/{e}/joueurs/{j}", tournoiId, equipe2Id, joueurId)
                        .session(authSession))
                .andExpect(status().isBadRequest());

        // Same team name and same player in a DIFFERENT tournament -> allowed
        String otherTournoiId = readId(mockMvc.perform(post("/api/tournois")
                        .session(authSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Autre Tournoi\",\"jeuId\":\"%s\",\"nbEquipes\":4,\"statut\":true}".formatted(jeuId)))
                .andExpect(status().isCreated())
                .andReturn());

        String otherEquipeId = readId(mockMvc.perform(post("/api/tournois/{tournoiId}/equipes", otherTournoiId)
                        .session(authSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Alpha\"}"))
                .andExpect(status().isCreated())
                .andReturn());

        mockMvc.perform(post("/api/tournois/{t}/equipes/{e}/joueurs/{j}", otherTournoiId, otherEquipeId, joueurId)
                        .session(authSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.joueurs", hasSize(1)));

        // 7. Create rounds & match, update score & award ranking points
        MvcResult roundsRes = mockMvc.perform(post("/api/tournois/{tournoiId}/rounds", tournoiId)
                        .session(authSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"numero\":1}]"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rounds", hasSize(1)))
                .andReturn();
        String roundId = objectMapper.readTree(roundsRes.getResponse().getContentAsString())
                .get("rounds").get(0).get("id").asText();

        MvcResult roundAfterMatch = mockMvc.perform(post("/api/rounds/{roundId}/matches", roundId)
                        .session(authSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "numero": 1,
                                  "equipeIds": ["%s", "%s"]
                                }
                                """.formatted(equipe1Id, equipe2Id)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.matches", hasSize(1)))
                .andReturn();
        String matchId = objectMapper.readTree(roundAfterMatch.getResponse().getContentAsString())
                .get("matches").get(0).get("id").asText();

        mockMvc.perform(patch("/api/tournois/{t}/matches/{m}/score", tournoiId, matchId)
                        .session(authSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"equipeId\":\"%s\",\"score\":5}".formatted(equipe1Id)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/tournois/{t}/equipes/{e}/evenements/{ev}", tournoiId, equipe1Id, evenementId)
                        .session(authSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.points").value(3));

        // 8. Public GET checks on matches and classement
        mockMvc.perform(get("/api/tournois/{t}/classement", tournoiId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nom").value("Alpha"))
                .andExpect(jsonPath("$[0].points").value(3));

        mockMvc.perform(get("/api/tournois/{t}/matches/{m}", tournoiId, matchId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.participations", hasSize(2)));
    }

    private String readId(MvcResult result) throws Exception {
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("id").asText();
    }
}
