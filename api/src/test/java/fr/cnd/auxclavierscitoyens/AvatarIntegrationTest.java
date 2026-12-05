package fr.cnd.auxclavierscitoyens;

import com.fasterxml.jackson.databind.ObjectMapper;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests d'intégration pour la génération interne d'avatars et logos SVG par seed.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
class AvatarIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void internalAvatarEndpointsShouldReturnDeterministicSafeSvg() throws Exception {
        MvcResult playerSvg1 = mockMvc.perform(get("/api/avatars/joueur").param("seed", "Sentinel01"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("image/svg+xml"))
                .andExpect(header().string("Content-Security-Policy", containsString("default-src 'none'")))
                .andExpect(content().string(containsString("<svg")))
                .andReturn();

        MvcResult playerSvg2 = mockMvc.perform(get("/api/avatars/joueur").param("seed", "Sentinel01"))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(playerSvg1.getResponse().getContentAsString())
                .isEqualTo(playerSvg2.getResponse().getContentAsString());

        mockMvc.perform(get("/api/avatars/equipe").param("seed", "Escadron Alpha"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("image/svg+xml"))
                .andExpect(content().string(containsString("<svg")))
                .andExpect(content().string(containsString("ES")));

        // Vérifie la neutralisation de payloads XSS passés dans la seed
        mockMvc.perform(get("/api/avatars/joueur").param("seed", "<script>alert(1)</script>"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("<script"))));
    }

    @Test
    void playerAndTeamCreationWithoutUrlShouldDefaultToInternalSeedAvatarAndUpdateOnRename() throws Exception {
        MvcResult reg = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"avatar.admin@cnd.fr\",\"motDePasse\":\"SecretPass2026!\",\"nom\":\"Avatar Admin\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        MockHttpSession session = (MockHttpSession) reg.getRequest().getSession(false);

        // Création joueur sans urlAvatar -> généré automatiquement avec la seed du tagname
        MvcResult playerRes = mockMvc.perform(post("/api/joueurs")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tagname\":\"CyberWolf\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.urlAvatar").value("/api/avatars/joueur?seed=CyberWolf"))
                .andReturn();
        String playerId = objectMapper.readTree(playerRes.getResponse().getContentAsString()).get("id").asText();

        // Renommage joueur -> la seed interne suit le nouveau tagname
        mockMvc.perform(put("/api/joueurs/{id}", playerId)
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tagname\":\"NovaFox\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.urlAvatar").value("/api/avatars/joueur?seed=NovaFox"));

        // Création jeu + tournoi + équipe sans urlImage
        MvcResult gameRes = mockMvc.perform(post("/api/jeux")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titre\":\"Avatar Game\",\"urlImage\":\"https://example.com/game.jpg\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String jeuId = objectMapper.readTree(gameRes.getResponse().getContentAsString()).get("id").asText();

        MvcResult tournoiRes = mockMvc.perform(post("/api/tournois")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Cup Avatar\",\"jeuId\":\"" + jeuId + "\",\"nbEquipes\":4,\"statut\":true}"))
                .andExpect(status().isCreated())
                .andReturn();
        String tournoiId = objectMapper.readTree(tournoiRes.getResponse().getContentAsString()).get("id").asText();

        MvcResult teamRes = mockMvc.perform(post("/api/tournois/{id}/equipes", tournoiId)
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Escadron Bleu\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.urlImage").value("/api/avatars/equipe?seed=Escadron%20Bleu"))
                .andReturn();
        String teamId = objectMapper.readTree(teamRes.getResponse().getContentAsString()).get("id").asText();

        // Renommage équipe -> la seed interne suit le nouveau nom
        mockMvc.perform(put("/api/tournois/{t}/equipes/{e}", tournoiId, teamId)
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Escadron Rouge\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.urlImage").value("/api/avatars/equipe?seed=Escadron%20Rouge"));

        // URL dangereuse toujours refusée
        mockMvc.perform(post("/api/joueurs")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tagname\":\"BadPlayer\",\"urlAvatar\":\"javascript:alert(1)\"}"))
                .andExpect(status().isBadRequest());
    }
}
