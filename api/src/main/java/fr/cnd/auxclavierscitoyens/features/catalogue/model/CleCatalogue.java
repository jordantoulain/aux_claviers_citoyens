package fr.cnd.auxclavierscitoyens.features.catalogue.model;

import java.util.Arrays;
import java.util.List;

/**
 * Identifiants secrets nécessaires aux bases de données de jeux qui en exigent.
 */
public enum CleCatalogue {

    /** Clé API RAWG. */
    RAWG_API_KEY(SourceCatalogue.RAWG, "apiKey", "Clé API"),

    /** Identifiant d'application Twitch (IGDB). */
    IGDB_CLIENT_ID(SourceCatalogue.IGDB, "clientId", "Client ID"),

    /** Secret d'application Twitch (IGDB). */
    IGDB_CLIENT_SECRET(SourceCatalogue.IGDB, "clientSecret", "Client secret");

    private final SourceCatalogue source;
    private final String champ;
    private final String libelle;

    CleCatalogue(SourceCatalogue source, String champ, String libelle) {
        this.source = source;
        this.champ = champ;
        this.libelle = libelle;
    }

    /**
     * @return source à laquelle appartient la clé
     */
    public SourceCatalogue getSource() {
        return source;
    }

    /**
     * @return nom du champ dans les échanges JSON
     */
    public String getChamp() {
        return champ;
    }

    /**
     * @return libellé affiché
     */
    public String getLibelle() {
        return libelle;
    }

    /**
     * @param source source de catalogue
     * @return clés requises par la source (vide si aucune)
     */
    public static List<CleCatalogue> pour(SourceCatalogue source) {
        return Arrays.stream(values()).filter(c -> c.source == source).toList();
    }
}
