package fr.cnd.auxclavierscitoyens;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests de non-régression des correctifs de sécurité (inscription, contrôle d'accès aux comptes,
 * fixation de session, limitation des tentatives de connexion, validation des entrées).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
class SecurityHardeningTest {

    private static final String ADMIN_EMAIL = "root.admin@example.fr";
    private static final String ADMIN_PASSWORD = "RootSecret2026!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private MockHttpSession adminSession;

    @BeforeEach
    void ensureBootstrapAdmin() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials(ADMIN_EMAIL, ADMIN_PASSWORD)))
                .andReturn();
        if (login.getResponse().getStatus() == 200) {
            adminSession = (MockHttpSession) login.getRequest().getSession(false);
            return;
        }
        // Premier compte : l'inscription anonyme est autorisée tant qu'aucun compte n'existe.
        MvcResult register = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registration(ADMIN_EMAIL, ADMIN_PASSWORD)))
                .andExpect(status().isCreated())
                .andReturn();
        adminSession = (MockHttpSession) register.getRequest().getSession(false);
    }

    @Test
    void anonymousRegistrationIsRejectedOnceAnAccountExists() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registration("intruder@example.fr", "Intruder2026!")))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials("intruder@example.fr", "Intruder2026!")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedAdminCanCreateAccountAndKeepsOwnSession() throws Exception {
        String email = uniqueEmail();
        mockMvc.perform(post("/api/auth/register")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registration(email, "Colleague2026!")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email));

        mockMvc.perform(get("/api/auth/me").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(ADMIN_EMAIL));
    }

    @Test
    void userCannotReadOrModifyAnotherAccount() throws Exception {
        String otherId = createAccount(uniqueEmail(), "OtherUser2026!");

        mockMvc.perform(get("/api/utilisateurs/{id}", otherId).session(adminSession))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/utilisateurs/{id}", otherId)
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"hijacked@example.fr\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/utilisateurs/{id}/password", otherId)
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motDePasseActuel\":\"whatever\",\"nouveauMotDePasse\":\"Hijacked2026!\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void passwordChangeRequiresCorrectCurrentPassword() throws Exception {
        String email = uniqueEmail();
        createAccount(email, "Initial2026!");
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials(email, "Initial2026!")))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        String id = readId(login);

        mockMvc.perform(patch("/api/utilisateurs/{id}/password", id)
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nouveauMotDePasse\":\"Changed2026!\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/utilisateurs/{id}/password", id)
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motDePasseActuel\":\"WrongPass2026!\",\"nouveauMotDePasse\":\"Changed2026!\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/utilisateurs/{id}/password", id)
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motDePasseActuel\":\"Initial2026!\",\"nouveauMotDePasse\":\"Changed2026!\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void loginIsTemporarilyBlockedAfterRepeatedFailures() throws Exception {
        String email = uniqueEmail();
        createAccount(email, "Correct2026!");

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(credentials(email, "BadGuess" + i + "!!")))
                    .andExpect(status().isUnauthorized());
        }

        // Même le bon mot de passe est refusé pendant le blocage.
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials(email, "Correct2026!")))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void sessionIdentifierIsRotatedOnLogin() throws Exception {
        MockHttpSession preLoginSession = new MockHttpSession();
        String idBefore = preLoginSession.getId();

        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .session(preLoginSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials(ADMIN_EMAIL, ADMIN_PASSWORD)))
                .andExpect(status().isOk())
                .andReturn();

        String idAfter = login.getRequest().getSession(false).getId();
        assertThat(idAfter).isNotEqualTo(idBefore);
    }

    @Test
    void imageUrlsMustUseHttps() throws Exception {
        mockMvc.perform(post("/api/jeux")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titre\":\"Jeu JS\",\"urlImage\":\"javascript:alert(1)\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/jeux")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titre\":\"Jeu HTTP\",\"urlImage\":\"http://example.com/a.png\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/jeux")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titre\":\"Jeu HTTPS " + UUID.randomUUID() + "\",\"urlImage\":\"https://example.com/a.png\"}"))
                .andExpect(status().isCreated());
    }

    private String createAccount(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registration(email, password)))
                .andExpect(status().isCreated())
                .andReturn();
        return readId(result);
    }

    private String readId(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }

    private static String uniqueEmail() {
        return "user." + UUID.randomUUID().toString().substring(0, 8) + "@example.fr";
    }

    private static String credentials(String email, String password) {
        return "{\"email\":\"%s\",\"motDePasse\":\"%s\"}".formatted(email, password);
    }

    private static String registration(String email, String password) {
        return "{\"email\":\"%s\",\"motDePasse\":\"%s\",\"nom\":\"Test\"}".formatted(email, password);
    }
}
