package fr.cnd.auxclavierscitoyens.features.auth.service;

import fr.cnd.auxclavierscitoyens.features.utilisateur.model.Utilisateur;
import fr.cnd.auxclavierscitoyens.features.utilisateur.repository.UtilisateurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests d'intégration de la double authentification TOTP et de la politique de mot de passe.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
class DoubleAuthentificationIntegrationTest {

    private static final String ADMIN_EMAIL = "securite.admin@example.fr";
    private static final String ADMIN_PASSWORD = "Vigilance#2026x";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TotpService totpService;

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    private MockHttpSession adminSession;

    @BeforeEach
    void ensureAdmin() throws Exception {
        MvcResult result = login(ADMIN_EMAIL, ADMIN_PASSWORD);
        if (result.getResponse().getStatus() != 200) {
            result = mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("email", ADMIN_EMAIL, "motDePasse", ADMIN_PASSWORD,
                                    "nom", "Admin Sécurité"))))
                    .andExpect(status().isCreated())
                    .andReturn();
        }
        adminSession = (MockHttpSession) result.getRequest().getSession(false);
    }

    @Test
    void weakPasswordsAreRejectedOnCreationAndChange() throws Exception {
        mockMvc.perform(post("/api/auth/register").session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", unique(), "motDePasse", "Azerty2026!!!"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("mot de passe courant")));
        mockMvc.perform(post("/api/auth/register").session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", unique(), "motDePasse", "Court1!"))))
                .andExpect(status().isBadRequest());

        String email = unique();
        String id = createAccount(email, "Prudence#2026y");
        MockHttpSession session = (MockHttpSession) login(email, "Prudence#2026y").getRequest().getSession(false);
        mockMvc.perform(patch("/api/utilisateurs/{id}/password", id).session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("motDePasseActuel", "Prudence#2026y",
                                "nouveauMotDePasse", "sanschiffre-ni-majuscule"))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(patch("/api/utilisateurs/{id}/password", id).session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("motDePasseActuel", "Prudence#2026y",
                                "nouveauMotDePasse", "Prudence#2026y"))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(patch("/api/utilisateurs/{id}/password", id).session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("motDePasseActuel", "Prudence#2026y",
                                "nouveauMotDePasse", "Horizon_Lointain-77"))))
                .andExpect(status().isOk());
    }

    @Test
    void legacyBcryptHashIsUpgradedToArgon2OnLogin() throws Exception {
        Utilisateur legacy = utilisateurRepository.save(new Utilisateur(
                unique(), new BCryptPasswordEncoder().encode("Ancien#Compte2024"), null));

        login(legacy.getEmail(), "Ancien#Compte2024");

        String hash = utilisateurRepository.findById(legacy.getId()).orElseThrow().getMotDePasse();
        assertThat(hash).startsWith("{argon2}");
        assertThat(login(legacy.getEmail(), "Ancien#Compte2024").getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void fullTotpLifecycle() throws Exception {
        String email = unique();
        String password = "Sentinelle#2026z";
        createAccount(email, password);
        MockHttpSession session = (MockHttpSession) login(email, password).getRequest().getSession(false);

        // Initialisation : mot de passe obligatoire
        mockMvc.perform(post("/api/auth/totp/initialisation").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("motDePasse", "Mauvais#Mot2026"))))
                .andExpect(status().isBadRequest());
        JsonNode init = body(mockMvc.perform(post("/api/auth/totp/initialisation").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("motDePasse", password))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.qrCode").value(org.hamcrest.Matchers.startsWith("data:image/svg+xml;base64,")))
                .andExpect(jsonPath("$.otpauthUri").value(org.hamcrest.Matchers.startsWith("otpauth://totp/")))
                .andReturn());
        String secret = init.path("secret").asString().replace(" ", "");

        // Activation avec le code de la période courante
        long step = totpService.currentStep();
        String activationCode = totpService.codeAt(secret, step);
        JsonNode activation = body(mockMvc.perform(post("/api/auth/totp/activation").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("code", activationCode))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codesSecours.length()").value(10))
                .andReturn());
        List<String> recovery = new ArrayList<>();
        activation.path("codesSecours").forEach(n -> recovery.add(n.asString()));

        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(jsonPath("$.totpActive").value(true));

        // Connexion : le mot de passe seul ne suffit plus
        MvcResult pending = login(email, password);
        assertThat(pending.getResponse().getStatus()).isEqualTo(202);
        assertThat(body(pending).path("totpRequis").asBoolean()).isTrue();
        MockHttpSession pendingSession = (MockHttpSession) pending.getRequest().getSession(false);
        mockMvc.perform(get("/api/auth/me").session(pendingSession)).andExpect(status().isUnauthorized());

        // Rejeu du code déjà utilisé à l'activation : refusé
        loginTotp(pendingSession, activationCode).andExpect(status().isUnauthorized());
        // Code de secours : accepté, une seule fois
        loginTotp(pendingSession, recovery.get(0)).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));
        mockMvc.perform(get("/api/auth/me").session(pendingSession)).andExpect(status().isOk());

        MockHttpSession second = (MockHttpSession) login(email, password).getRequest().getSession(false);
        loginTotp(second, recovery.get(0)).andExpect(status().isUnauthorized());
        loginTotp(second, recovery.get(1).toLowerCase().replace("-", "")).andExpect(status().isOk());

        // Sans étape intermédiaire, le code TOTP seul est refusé
        loginTotp(new MockHttpSession(), totpService.codeAt(secret, totpService.currentStep())).andExpect(status().isUnauthorized());

        // Désactivation : mot de passe + code TOTP valide
        mockMvc.perform(post("/api/auth/totp/desactivation").session(second)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("motDePasse", password,
                                "code", totpService.codeAt(secret, totpService.currentStep() + 1)))))
                .andExpect(status().isOk());
        assertThat(login(email, password).getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void totpEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(post("/api/auth/totp/initialisation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("motDePasse", ADMIN_PASSWORD))))
                .andExpect(status().isUnauthorized());
    }

    private org.springframework.test.web.servlet.ResultActions loginTotp(MockHttpSession session, String code)
            throws Exception {
        return mockMvc.perform(post("/api/auth/login/totp").session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("code", code))));
    }

    private MvcResult login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "motDePasse", password))))
                .andReturn();
    }

    private String createAccount(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register").session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "motDePasse", password))))
                .andExpect(status().isCreated())
                .andReturn();
        return body(result).path("id").asString();
    }

    private JsonNode body(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String json(Map<String, String> values) {
        return objectMapper.writeValueAsString(values);
    }

    private static String unique() {
        return "u" + UUID.randomUUID().toString().substring(0, 8) + "@example.fr";
    }
}
