package fr.cnd.auxclavierscitoyens.features.avatar.service;

import fr.cnd.auxclavierscitoyens.features.avatar.model.AvatarKind;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;

/**
 * Service de génération déterministe d'images SVG pour les joueurs et les équipes à partir d'une seed.
 * <p>
 * Aucune requête réseau externe n'est effectuée ; les rendus sont reproductibles pour une seed donnée
 * et strictement nettoyés contre toute injection SVG/XSS.
 */
@Service
public class AvatarService {

    /**
     * Préfixe canonique de l'endpoint interne d'avatar joueur.
     */
    public static final String JOUEUR_AVATAR_PREFIX = "/api/avatars/joueur?seed=";

    /**
     * Préfixe canonique de l'endpoint interne de logo d'équipe.
     */
    public static final String EQUIPE_LOGO_PREFIX = "/api/avatars/equipe?seed=";

    private static final List<Palette> PALETTES = List.of(
            new Palette("#0F172A", "#000091", "#38BDF8", "#E1000F"),
            new Palette("#111827", "#1D4ED8", "#60A5FA", "#F59E0B"),
            new Palette("#18181B", "#B91C1C", "#FB7185", "#FBBF24"),
            new Palette("#0F172A", "#0F766E", "#2DD4BF", "#F8FAFC"),
            new Palette("#1E1B4B", "#4338CA", "#A5B4FC", "#F43F5E"),
            new Palette("#141824", "#0369A1", "#38BDF8", "#F97316"),
            new Palette("#1C1917", "#B45309", "#FCD34D", "#E2E8F0"),
            new Palette("#090D16", "#000091", "#E1000F", "#FFFFFF")
    );

    /**
     * Constructeur par défaut.
     */
    public AvatarService() {
    }

    /**
     * Construit l'URL interne relative d'avatar pour un joueur à partir d'une seed (ex. tagname).
     *
     * @param seed valeur d'initialisation (tagname ou identifiant)
     * @return chemin relatif vers l'API interne
     */
    public String buildJoueurAvatarUrl(String seed) {
        return JOUEUR_AVATAR_PREFIX + encodeSeed(seed, "player");
    }

    /**
     * Construit l'URL interne relative de logo pour une équipe à partir d'une seed (ex. nom d'équipe).
     *
     * @param seed valeur d'initialisation (nom d'équipe ou identifiant)
     * @return chemin relatif vers l'API interne
     */
    public String buildEquipeLogoUrl(String seed) {
        return EQUIPE_LOGO_PREFIX + encodeSeed(seed, "team");
    }

    /**
     * Génère le SVG déterministe correspondant au type et à la seed fournis.
     *
     * @param kind type d'image ({@link AvatarKind#JOUEUR} ou {@link AvatarKind#EQUIPE})
     * @param seed chaîne source servant de graine
     * @return document SVG complet prêt à être servi en {@code image/svg+xml}
     */
    public String generateSvg(AvatarKind kind, String seed) {
        String normalizedSeed = normalizeSeed(seed, kind == AvatarKind.JOUEUR ? "player" : "team");
        byte[] hash = sha256(kind.name() + ":" + normalizedSeed);
        Palette palette = PALETTES.get(Byte.toUnsignedInt(hash[0]) % PALETTES.size());
        String monogram = extractMonogram(normalizedSeed);

        return switch (kind) {
            case JOUEUR -> renderPlayerSvg(hash, palette, monogram);
            case EQUIPE -> renderTeamSvg(hash, palette, monogram);
        };
    }

    private String renderPlayerSvg(byte[] hash, Palette palette, String monogram) {
        StringBuilder svg = new StringBuilder(1024);
        int visorStyle = Byte.toUnsignedInt(hash[1]) % 3;
        int accentAngle = (Byte.toUnsignedInt(hash[2]) % 4) * 90;

        svg.append("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 128 128\" width=\"128\" height=\"128\" role=\"img\" aria-label=\"Avatar joueur\">");
        svg.append("<rect width=\"128\" height=\"128\" fill=\"").append(palette.bg()).append("\"/>");

        // Motif géométrique d'arrière-plan déterministe
        svg.append("<g transform=\"rotate(").append(accentAngle).append(" 64 64)\" opacity=\"0.22\">");
        svg.append("<polygon points=\"0,0 72,0 0,72\" fill=\"").append(palette.primary()).append("\"/>");
        svg.append("<polygon points=\"128,128 64,128 128,64\" fill=\"").append(palette.highlight()).append("\"/>");
        svg.append("</g>");

        // Grille 5x3 symétrique façon motif cyber sur le torse/casque
        svg.append("<g opacity=\"0.28\">");
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                int bitIndex = row * 3 + col;
                if (((Byte.toUnsignedInt(hash[3 + (bitIndex / 8)]) >> (bitIndex % 8)) & 1) == 1) {
                    int size = 12;
                    int xLeft = 34 + col * size;
                    int xRight = 34 + (4 - col) * size;
                    int y = 8 + row * size;
                    svg.append("<rect x=\"").append(xLeft).append("\" y=\"").append(y)
                            .append("\" width=\"").append(size).append("\" height=\"").append(size)
                            .append("\" fill=\"").append(palette.accent()).append("\"/>");
                    if (xRight != xLeft) {
                        svg.append("<rect x=\"").append(xRight).append("\" y=\"").append(y)
                                .append("\" width=\"").append(size).append("\" height=\"").append(size)
                                .append("\" fill=\"").append(palette.accent()).append("\"/>");
                    }
                }
            }
        }
        svg.append("</g>");

        // Silhouette joueur (épaules + tête/casque)
        svg.append("<path d=\"M22 128 C24 94 42 84 64 84 C86 84 104 94 106 128 Z\" fill=\"")
                .append(palette.primary()).append("\"/>");
        svg.append("<circle cx=\"64\" cy=\"54\" r=\"24\" fill=\"").append(palette.accent()).append("\"/>");
        svg.append("<circle cx=\"64\" cy=\"54\" r=\"20\" fill=\"").append(palette.bg()).append("\"/>");

        // Visière e-sport déterministe
        if (visorStyle == 0) {
            svg.append("<rect x=\"47\" y=\"48\" width=\"34\" height=\"10\" fill=\"").append(palette.accent()).append("\"/>");
        } else if (visorStyle == 1) {
            svg.append("<polygon points=\"46,49 82,49 76,59 52,59\" fill=\"").append(palette.highlight()).append("\"/>");
        } else {
            svg.append("<rect x=\"47\" y=\"49\" width=\"15\" height=\"9\" fill=\"").append(palette.accent()).append("\"/>");
            svg.append("<rect x=\"66\" y=\"49\" width=\"15\" height=\"9\" fill=\"").append(palette.accent()).append("\"/>");
        }

        // Badge monogramme en bas
        svg.append("<rect x=\"44\" y=\"98\" width=\"40\" height=\"20\" fill=\"").append(palette.bg()).append("\" opacity=\"0.88\"/>");
        svg.append("<text x=\"64\" y=\"112\" text-anchor=\"middle\" font-family=\"ui-sans-serif,system-ui,sans-serif\" font-size=\"12\" font-weight=\"700\" letter-spacing=\"1.5\" fill=\"#FFFFFF\">")
                .append(monogram).append("</text>");
        svg.append("</svg>");
        return svg.toString();
    }

    private String renderTeamSvg(byte[] hash, Palette palette, String monogram) {
        StringBuilder svg = new StringBuilder(1200);
        svg.append("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 128 128\" width=\"128\" height=\"128\" role=\"img\" aria-label=\"Logo équipe\">");
        svg.append("<rect width=\"128\" height=\"128\" fill=\"").append(palette.bg()).append("\"/>");

        // Bande diagonale tactique
        svg.append("<polygon points=\"0,96 96,0 128,0 128,32 32,128 0,128\" fill=\"")
                .append(palette.primary()).append("\" opacity=\"0.45\"/>");

        // Blason hexagonal / écusson central
        svg.append("<polygon points=\"64,12 108,28 102,84 64,116 26,84 20,28\" fill=\"")
                .append(palette.primary()).append("\" stroke=\"").append(palette.accent())
                .append("\" stroke-width=\"3\"/>");

        // Identicon symétrique 5x5 à l'intérieur du blason
        int cell = 10;
        int startX = 39;
        int startY = 34;
        for (int row = 0; row < 5; row++) {
            for (int col = 0; col < 3; col++) {
                int bitIndex = row * 3 + col;
                int byteVal = Byte.toUnsignedInt(hash[4 + (bitIndex / 8)]);
                boolean active = ((byteVal >> (bitIndex % 8)) & 1) == 1;
                if (active) {
                    String fill = (row + col) % 2 == 0 ? palette.accent() : palette.highlight();
                    int xLeft = startX + col * cell;
                    int xRight = startX + (4 - col) * cell;
                    int y = startY + row * cell;
                    svg.append("<rect x=\"").append(xLeft).append("\" y=\"").append(y)
                            .append("\" width=\"").append(cell).append("\" height=\"").append(cell)
                            .append("\" fill=\"").append(fill).append("\"/>");
                    if (xRight != xLeft) {
                        svg.append("<rect x=\"").append(xRight).append("\" y=\"").append(y)
                                .append("\" width=\"").append(cell).append("\" height=\"").append(cell)
                                .append("\" fill=\"").append(fill).append("\"/>");
                    }
                }
            }
        }

        // Cartouche monogramme de l'équipe
        svg.append("<rect x=\"38\" y=\"88\" width=\"52\" height=\"20\" fill=\"").append(palette.bg()).append("\" opacity=\"0.92\"/>");
        svg.append("<text x=\"64\" y=\"102\" text-anchor=\"middle\" font-family=\"ui-sans-serif,system-ui,sans-serif\" font-size=\"12\" font-weight=\"800\" letter-spacing=\"1.5\" fill=\"#FFFFFF\">")
                .append(monogram).append("</text>");
        svg.append("</svg>");
        return svg.toString();
    }

    private String encodeSeed(String seed, String fallback) {
        String normalized = normalizeSeed(seed, fallback);
        return URLEncoder.encode(normalized, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private String normalizeSeed(String seed, String fallback) {
        if (seed == null || seed.isBlank()) {
            return fallback;
        }
        String trimmed = seed.trim();
        return trimmed.length() > 150 ? trimmed.substring(0, 150) : trimmed;
    }

    private String extractMonogram(String seed) {
        StringBuilder letters = new StringBuilder(2);
        for (int i = 0; i < seed.length() && letters.length() < 2; i++) {
            char c = Character.toUpperCase(seed.charAt(i));
            if ((c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')) {
                letters.append(c);
            }
        }
        return letters.isEmpty() ? "AC" : letters.toString();
    }

    private byte[] sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return digest.digest(input.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algorithme SHA-256 indisponible", e);
        }
    }

    private record Palette(String bg, String primary, String accent, String highlight) {
    }
}
