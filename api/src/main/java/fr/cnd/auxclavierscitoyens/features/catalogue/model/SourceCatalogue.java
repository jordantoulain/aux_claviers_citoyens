package fr.cnd.auxclavierscitoyens.features.catalogue.model;

/**
 * Bases de données publiques de jeux vidéo interrogeables depuis le back-office.
 */
public enum SourceCatalogue {

    /** Boutique Steam : aucune clé requise. */
    STEAM("Steam", false),

    /** FreeToGame : catalogue des jeux gratuits, aucune clé requise. */
    FREETOGAME("FreeToGame", false),

    /** RAWG Video Games Database : clé API gratuite requise ({@code RAWG_API_KEY}). */
    RAWG("RAWG", true),

    /** IGDB (Twitch) : identifiants Twitch requis ({@code IGDB_CLIENT_ID} / {@code IGDB_CLIENT_SECRET}). */
    IGDB("IGDB (Twitch)", true);

    private final String libelle;
    private final boolean cleRequise;

    SourceCatalogue(String libelle, boolean cleRequise) {
        this.libelle = libelle;
        this.cleRequise = cleRequise;
    }

    /**
     * @return nom affiché de la source
     */
    public String getLibelle() {
        return libelle;
    }

    /**
     * @return {@code true} si la source nécessite une clé API côté serveur
     */
    public boolean isCleRequise() {
        return cleRequise;
    }
}
