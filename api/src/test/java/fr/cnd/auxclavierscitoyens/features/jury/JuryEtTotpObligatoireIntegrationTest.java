package fr.cnd.auxclavierscitoyens.features.jury;

import fr.cnd.auxclavierscitoyens.features.auth.service.TotpService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests d'intégration du rôle jury et de la double authentification obligatoire : un compte sans
 * TOTP n'accède qu'à son enrôlement, et un jury ne gère que les équipes des tournois attribués.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "app.security.totp.obligatoire=true")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
class JuryEtTotpObligatoireIntegrationTest {

    private static final String ADMIN_EMAIL = "jury.admin@example.fr";
    private static final String ADMIN_PASSWORD = "Arbitrage#2026a";
    private static final String JURY_PASSWORD = "Delibere#2026b";

    /** Codes de secours de l'administrateur, consommés pour chaque nouvelle connexion. */
    private static final Deque<String> ADMIN_CODES = new ArrayDeque<>();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TotpService totpService;

    private MockHttpSession adminSession;

    @BeforeEach
    void ensureAdmin() throws Exception {
        if (ADMIN_CODES.isEmpty()) {
            // Premier compte : la session ouverte à l'inscription est limitée à l'enrôlement TOTP.
            MvcResult register = mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("email", ADMIN_EMAIL, "motDePasse", ADMIN_PASSWORD))))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.role").value("ADMIN"))
                    .andExpect(jsonPath("$.totpActive").value(false))
                    .andExpect(jsonPath("$.totpObligatoire").value(true))
                    .andReturn();
            MockHttpSession session = session(register);
            mockMvc.perform(get("/api/jurys").session(session)).andExpect(status().isForbidden());
            mockMvc.perform(post("/api/jeux").session(session)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("titre", "Interdit", "urlImage", "https://example.fr/i.png"))))
                    .andExpect(status().isForbidden());
            ADMIN_CODES.addAll(enroler(session, ADMIN_PASSWORD));
        }
        adminSession = connecterAvecCodeSecours(ADMIN_EMAIL, ADMIN_PASSWORD, ADMIN_CODES.pop());
    }

    @Test
    void compteSansTotpNAccedeQuALEnrolement() throws Exception {
        UUID tournoi = creerTournoi();
        String email = unique();
        JsonNode jury = creerJury(email, List.of(tournoi));
        String juryId = jury.path("id").asString();

        MvcResult login = login(email, JURY_PASSWORD);
        assertThat(login.getResponse().getStatus()).isEqualTo(200);
        MockHttpSession session = session(login);

        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("JURY"))
                .andExpect(jsonPath("$.totpActive").value(false))
                .andExpect(jsonPath("$.tournoisAttribues[0]").value(tournoi.toString()));
        // Tout le reste est refusé, y compris sur le tournoi attribué
        creerEquipe(session, tournoi, "Avant enrôlement").andExpect(status().isForbidden());
        mockMvc.perform(get("/api/utilisateurs/{id}", juryId).session(session)).andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/utilisateurs/{id}/password", juryId).session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("motDePasseActuel", JURY_PASSWORD,
                                "nouveauMotDePasse", "Nouveau#Secret2026"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/auth/totp/codes-secours").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("code", "123456"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/auth/register").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", unique(), "motDePasse", "Intrusion#2026c"))))
                .andExpect(status().isForbidden());

        // Après l'enrôlement, la même session reçoit les droits du jury
        enroler(session, JURY_PASSWORD);
        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(jsonPath("$.totpActive").value(true));
        creerEquipe(session, tournoi, "Après enrôlement").andExpect(status().isCreated());

        // La connexion suivante exige le second facteur
        assertThat(login(email, JURY_PASSWORD).getResponse().getStatus()).isEqualTo(202);
    }

    @Test
    void desactivationDuTotpRefuseeQuandObligatoire() throws Exception {
        mockMvc.perform(post("/api/auth/totp/desactivation").session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("motDePasse", ADMIN_PASSWORD, "code", ADMIN_CODES.peek()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("obligatoire")));
        mockMvc.perform(get("/api/auth/me").session(adminSession))
                .andExpect(jsonPath("$.totpActive").value(true));
    }

    @Test
    void juryEstLimiteAuxEquipesDeSesTournois() throws Exception {
        UUID attribue = creerTournoi();
        UUID autre = creerTournoi();
        String email = unique();
        String juryId = creerJury(email, List.of(attribue)).path("id").asString();
        MockHttpSession jury = session(login(email, JURY_PASSWORD));
        enroler(jury, JURY_PASSWORD);

        UUID joueur = UUID.fromString(body(mockMvc.perform(post("/api/joueurs").session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("tagname", "joueur-" + UUID.randomUUID().toString().substring(0, 8)))))
                .andExpect(status().isCreated()).andReturn()).path("id").asString());
        UUID equipeAutre = UUID.fromString(body(creerEquipe(adminSession, autre, "Équipe admin")
                .andExpect(status().isCreated()).andReturn()).path("id").asString());

        // Tournoi attribué : inscription d'équipe et affectation de joueurs autorisées
        UUID equipe = UUID.fromString(body(creerEquipe(jury, attribue, "Équipe du jury")
                .andExpect(status().isCreated()).andReturn()).path("id").asString());
        mockMvc.perform(post("/api/tournois/{t}/equipes/{e}/joueurs/{j}", attribue, equipe, joueur).session(jury))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/tournois/{t}/equipes/{e}", attribue, equipe).session(jury)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nom", "Équipe renommée"))))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/tournois/{t}/equipes/{e}/joueurs/{j}", attribue, equipe, joueur).session(jury))
                .andExpect(status().isOk());
        // Les points de classement restent réservés aux administrateurs
        mockMvc.perform(put("/api/tournois/{t}/equipes/{e}", attribue, equipe).session(jury)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"points\": 99}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/tournois/{t}/equipes/{e}/evenements/{ev}", attribue, equipe, UUID.randomUUID())
                        .session(jury))
                .andExpect(status().isForbidden());

        // Tournoi non attribué : tout est refusé
        creerEquipe(jury, autre, "Intrusion").andExpect(status().isForbidden());
        mockMvc.perform(post("/api/tournois/{t}/equipes/{e}/joueurs/{j}", autre, equipeAutre, joueur).session(jury))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/tournois/{t}/equipes/{e}", autre, equipeAutre).session(jury))
                .andExpect(status().isForbidden());

        // Fonctions d'administration refusées
        mockMvc.perform(post("/api/tournois").session(jury)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tournoiJson(creerJeu())))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/jeux").session(jury)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("titre", "Jeu du jury", "urlImage", "https://example.fr/i.png"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/jurys").session(jury)).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/jurys/{id}/tournois/{t}", juryId, autre).session(jury))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/auth/register").session(jury)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", unique(), "motDePasse", "Intrusion#2026c"))))
                .andExpect(status().isForbidden());

        // Retrait du tournoi par l'administrateur : l'accès est immédiatement perdu
        mockMvc.perform(delete("/api/jurys/{id}/tournois/{t}", juryId, attribue).session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tournois.length()").value(0));
        creerEquipe(jury, attribue, "Après retrait").andExpect(status().isForbidden());
    }

    @Test
    void administrateurGereLesComptesJury() throws Exception {
        UUID tournoi = creerTournoi();
        String email = unique();
        String juryId = creerJury(email, List.of()).path("id").asString();

        mockMvc.perform(post("/api/jurys/{id}/tournois/{t}", juryId, tournoi).session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tournois[0].id").value(tournoi.toString()));
        mockMvc.perform(get("/api/jurys").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.email == '" + email + "')].totpActive").value(false));
        // Mot de passe faible, doublon, tournoi inconnu
        mockMvc.perform(post("/api/jurys").session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", unique(), "motDePasse", "Azerty2026!!!"))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/jurys").session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "motDePasse", JURY_PASSWORD))))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/jurys/{id}/tournois/{t}", juryId, UUID.randomUUID()).session(adminSession))
                .andExpect(status().isNotFound());
        // Un administrateur n'est pas un jury : il ne peut être ni modifié ni supprimé ici
        String adminId = body(mockMvc.perform(get("/api/auth/me").session(adminSession)).andReturn())
                .path("id").asString();
        mockMvc.perform(delete("/api/jurys/{id}", adminId).session(adminSession)).andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/jurys/{id}", juryId).session(adminSession)).andExpect(status().isOk());
        assertThat(login(email, JURY_PASSWORD).getResponse().getStatus()).isEqualTo(401);
    }

    /** Enrôle le TOTP du compte de la session et retourne ses codes de secours. */
    private List<String> enroler(MockHttpSession session, String password) throws Exception {
        JsonNode init = body(mockMvc.perform(post("/api/auth/totp/initialisation").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("motDePasse", password))))
                .andExpect(status().isOk())
                .andReturn());
        String secret = init.path("secret").asString().replace(" ", "");
        JsonNode activation = body(mockMvc.perform(post("/api/auth/totp/activation").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("code", totpService.codeAt(secret, totpService.currentStep())))))
                .andExpect(status().isOk())
                .andReturn());
        List<String> codes = new java.util.ArrayList<>();
        activation.path("codesSecours").forEach(n -> codes.add(n.asString()));
        return codes;
    }

    private MockHttpSession connecterAvecCodeSecours(String email, String password, String code) throws Exception {
        MvcResult pending = login(email, password);
        assertThat(pending.getResponse().getStatus()).isEqualTo(202);
        MockHttpSession session = session(pending);
        mockMvc.perform(post("/api/auth/login/totp").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("code", code))))
                .andExpect(status().isOk());
        return session;
    }

    private JsonNode creerJury(String email, List<UUID> tournois) throws Exception {
        Map<String, Object> payload = Map.of("email", email, "motDePasse", JURY_PASSWORD, "nom", "Jury Test",
                "tournoiIds", tournois);
        return body(mockMvc.perform(post("/api/jurys").session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isCreated())
                .andReturn());
    }

    private UUID creerJeu() throws Exception {
        return UUID.fromString(body(mockMvc.perform(post("/api/jeux").session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("titre", "Jeu " + UUID.randomUUID().toString().substring(0, 8),
                                "urlImage", "https://example.fr/jeu.png"))))
                .andExpect(status().isCreated())
                .andReturn()).path("id").asString());
    }

    private UUID creerTournoi() throws Exception {
        return UUID.fromString(body(mockMvc.perform(post("/api/tournois").session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tournoiJson(creerJeu())))
                .andExpect(status().isCreated())
                .andReturn()).path("id").asString());
    }

    private String tournoiJson(UUID jeuId) {
        return objectMapper.writeValueAsString(Map.of("nom", "Tournoi " + UUID.randomUUID().toString().substring(0, 8),
                "jeuId", jeuId.toString(), "nbEquipes", 4));
    }

    private ResultActions creerEquipe(MockHttpSession session, UUID tournoi, String nom) throws Exception {
        return mockMvc.perform(post("/api/tournois/{t}/equipes", tournoi).session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("nom", nom))));
    }

    private MvcResult login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "motDePasse", password))))
                .andReturn();
    }

    private static MockHttpSession session(MvcResult result) {
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private JsonNode body(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String json(Map<String, String> values) {
        return objectMapper.writeValueAsString(values);
    }

    private static String unique() {
        return "j" + UUID.randomUUID().toString().substring(0, 8) + "@example.fr";
    }
}
