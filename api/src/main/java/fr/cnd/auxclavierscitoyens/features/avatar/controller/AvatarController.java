package fr.cnd.auxclavierscitoyens.features.avatar.controller;

import fr.cnd.auxclavierscitoyens.features.avatar.model.AvatarKind;
import fr.cnd.auxclavierscitoyens.features.avatar.service.AvatarService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.TimeUnit;

/**
 * Contrôleur REST public générant en interne les avatars SVG de joueurs et les logos d'équipes.
 */
@RestController
@RequestMapping("/api/avatars")
@Tag(name = "Avatars", description = "Génération interne d'images SVG par seed pour joueurs et équipes")
public class AvatarController {

    private static final MediaType SVG_MEDIA_TYPE = MediaType.valueOf("image/svg+xml;charset=UTF-8");

    private final AvatarService avatarService;

    /**
     * Initialise le contrôleur d'avatars.
     *
     * @param avatarService service de génération SVG
     */
    public AvatarController(AvatarService avatarService) {
        this.avatarService = avatarService;
    }

    /**
     * Génère l'avatar SVG d'un joueur à partir d'une seed (tagname, username, etc.).
     *
     * @param seed graine de génération
     * @return image SVG déterministe
     */
    @Operation(summary = "Generate deterministic SVG avatar for a player")
    @GetMapping(value = "/joueur", produces = "image/svg+xml")
    public ResponseEntity<String> getJoueurAvatar(@RequestParam(defaultValue = "player") String seed) {
        return buildSvgResponse(avatarService.generateSvg(AvatarKind.JOUEUR, seed));
    }

    /**
     * Génère le blason SVG d'une équipe à partir d'une seed (nom d'équipe, identifiant, etc.).
     *
     * @param seed graine de génération
     * @return image SVG déterministe
     */
    @Operation(summary = "Generate deterministic SVG crest for a team")
    @GetMapping(value = "/equipe", produces = "image/svg+xml")
    public ResponseEntity<String> getEquipeLogo(@RequestParam(defaultValue = "team") String seed) {
        return buildSvgResponse(avatarService.generateSvg(AvatarKind.EQUIPE, seed));
    }

    private ResponseEntity<String> buildSvgResponse(String svg) {
        return ResponseEntity.ok()
                .contentType(SVG_MEDIA_TYPE)
                .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePublic())
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Security-Policy", "default-src 'none'; style-src 'unsafe-inline'")
                .body(svg);
    }
}
