package fr.cnd.auxclavierscitoyens.features.jeu.controller;

import fr.cnd.auxclavierscitoyens.common.MessageResponseDto;
import fr.cnd.auxclavierscitoyens.config.OpenApiConfig;
import fr.cnd.auxclavierscitoyens.features.jeu.dto.CreateEvenementRequestDto;
import fr.cnd.auxclavierscitoyens.features.jeu.dto.EvenementResponseDto;
import fr.cnd.auxclavierscitoyens.features.jeu.service.JeuService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Contrôleur REST de gestion des évènements de jeu.
 */
@RestController
@RequestMapping("/api/evenements")
@Tag(name = "Évènements", description = "Catalogue des évènements utilisables dans les barèmes")
public class EvenementController {

    private final JeuService jeuService;

    /**
     * Initialise le contrôleur des évènements.
     *
     * @param jeuService service métier des jeux et évènements
     */
    public EvenementController(JeuService jeuService) {
        this.jeuService = jeuService;
    }

    /**
     * Liste tous les évènements enregistrés.
     *
     * @return liste des évènements
     */
    @Operation(summary = "List events")
    @GetMapping
    public List<EvenementResponseDto> listEvenements() {
        return jeuService.listEvenements();
    }

    /**
     * Crée un nouvel évènement.
     *
     * @param request données de l'évènement
     * @return évènement créé (HTTP 201)
     */
    @Operation(summary = "Create an event", security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @PostMapping
    public ResponseEntity<EvenementResponseDto> createEvenement(@Valid @RequestBody CreateEvenementRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(jeuService.createEvenement(request));
    }

    /**
     * Supprime un évènement par ID.
     *
     * @param evenementId identifiant UUID
     * @return message de confirmation
     */
    @Operation(summary = "Delete an event", security = @SecurityRequirement(name = OpenApiConfig.SESSION_SECURITY_SCHEME))
    @DeleteMapping("/{evenementId}")
    public MessageResponseDto deleteEvenement(@PathVariable UUID evenementId) {
        return jeuService.deleteEvenement(evenementId);
    }
}
