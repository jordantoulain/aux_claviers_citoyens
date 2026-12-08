package fr.cnd.auxclavierscitoyens.features.jury.controller;

import fr.cnd.auxclavierscitoyens.common.MessageResponseDto;
import fr.cnd.auxclavierscitoyens.config.OpenApiConfig;
import fr.cnd.auxclavierscitoyens.features.jury.dto.CreateJuryRequestDto;
import fr.cnd.auxclavierscitoyens.features.jury.dto.JuryResponseDto;
import fr.cnd.auxclavierscitoyens.features.jury.service.JuryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Gestion des comptes jury par les administrateurs.
 */
@RestController
@RequestMapping("/api/jurys")
@Tag(name = "Jurys", description = "Comptes jury et attribution des tournois (administrateurs)")
@SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME)
public class JuryController {

    private final JuryService juryService;

    /**
     * Initialise le contrôleur.
     *
     * @param juryService service des jurys
     */
    public JuryController(JuryService juryService) {
        this.juryService = juryService;
    }

    /**
     * Liste les comptes jury.
     *
     * @return jurys et tournois attribués
     */
    @Operation(summary = "List jury accounts")
    @GetMapping
    public List<JuryResponseDto> lister() {
        return juryService.lister();
    }

    /**
     * Crée un compte jury.
     *
     * @param request données du compte
     * @return jury créé (HTTP 201)
     */
    @Operation(summary = "Create a jury account")
    @PostMapping
    public ResponseEntity<JuryResponseDto> creer(@Valid @RequestBody CreateJuryRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(juryService.creer(request));
    }

    /**
     * Supprime un compte jury.
     *
     * @param juryId identifiant du jury
     * @return confirmation
     */
    @Operation(summary = "Delete a jury account")
    @DeleteMapping("/{juryId}")
    public MessageResponseDto supprimer(@PathVariable UUID juryId) {
        return juryService.supprimer(juryId);
    }

    /**
     * Attribue un tournoi à un jury.
     *
     * @param juryId    identifiant du jury
     * @param tournoiId identifiant du tournoi
     * @return jury mis à jour
     */
    @Operation(summary = "Assign a tournament to a jury")
    @PostMapping("/{juryId}/tournois/{tournoiId}")
    public JuryResponseDto attribuerTournoi(@PathVariable UUID juryId, @PathVariable UUID tournoiId) {
        return juryService.attribuerTournoi(juryId, tournoiId);
    }

    /**
     * Retire un tournoi à un jury.
     *
     * @param juryId    identifiant du jury
     * @param tournoiId identifiant du tournoi
     * @return jury mis à jour
     */
    @Operation(summary = "Remove a tournament from a jury")
    @DeleteMapping("/{juryId}/tournois/{tournoiId}")
    public JuryResponseDto retirerTournoi(@PathVariable UUID juryId, @PathVariable UUID tournoiId) {
        return juryService.retirerTournoi(juryId, tournoiId);
    }
}
