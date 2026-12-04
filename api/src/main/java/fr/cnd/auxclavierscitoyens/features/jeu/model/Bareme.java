package fr.cnd.auxclavierscitoyens.features.jeu.model;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

/**
 * Entité JPA modélisant le barème (association {@code VALOIR}) reliant un {@link Jeu} à un {@link Evenement}.
 */
@Entity
@Table(name = "bareme")
public class Bareme {

    @EmbeddedId
    private BaremeId id = new BaremeId();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("jeuId")
    @JoinColumn(name = "id_jeu", nullable = false)
    private Jeu jeu;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("evenementId")
    @JoinColumn(name = "id_evenement", nullable = false)
    private Evenement evenement;

    @Column(nullable = false)
    private int points;

    /**
     * Constructeur JPA.
     */
    public Bareme() {
    }

    /**
     * Crée un barème.
     *
     * @param jeu       jeu concerné
     * @param evenement évènement associé
     * @param points    points attribués
     */
    public Bareme(Jeu jeu, Evenement evenement, int points) {
        this.jeu = jeu;
        this.evenement = evenement;
        this.points = points;
        this.id = new BaremeId(jeu.getId(), evenement.getId());
    }

    /**
     * @return clé composite
     */
    public BaremeId getId() {
        return id;
    }

    /**
     * @param id clé composite
     */
    public void setId(BaremeId id) {
        this.id = id;
    }

    /**
     * @return jeu associé
     */
    public Jeu getJeu() {
        return jeu;
    }

    /**
     * @param jeu jeu associé
     */
    public void setJeu(Jeu jeu) {
        this.jeu = jeu;
    }

    /**
     * @return évènement associé
     */
    public Evenement getEvenement() {
        return evenement;
    }

    /**
     * @param evenement évènement associé
     */
    public void setEvenement(Evenement evenement) {
        this.evenement = evenement;
    }

    /**
     * @return nombre de points
     */
    public int getPoints() {
        return points;
    }

    /**
     * @param points nombre de points
     */
    public void setPoints(int points) {
        this.points = points;
    }
}
