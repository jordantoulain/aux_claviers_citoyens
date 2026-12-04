package fr.cnd.auxclavierscitoyens.features.jeu.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/**
 * Clé composite de l'association {@code bareme} ({@code id_jeu}, {@code id_evenement}).
 */
@Embeddable
public class BaremeId implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Column(name = "id_jeu")
    private UUID jeuId;

    @Column(name = "id_evenement")
    private UUID evenementId;

    /**
     * Constructeur JPA.
     */
    public BaremeId() {
    }

    /**
     * Construit une clé composite.
     *
     * @param jeuId       identifiant du jeu
     * @param evenementId identifiant de l'évènement
     */
    public BaremeId(UUID jeuId, UUID evenementId) {
        this.jeuId = jeuId;
        this.evenementId = evenementId;
    }

    /**
     * @return identifiant du jeu
     */
    public UUID getJeuId() {
        return jeuId;
    }

    /**
     * @param jeuId identifiant du jeu
     */
    public void setJeuId(UUID jeuId) {
        this.jeuId = jeuId;
    }

    /**
     * @return identifiant de l'évènement
     */
    public UUID getEvenementId() {
        return evenementId;
    }

    /**
     * @param evenementId identifiant de l'évènement
     */
    public void setEvenementId(UUID evenementId) {
        this.evenementId = evenementId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof BaremeId that)) {
            return false;
        }
        return Objects.equals(jeuId, that.jeuId) && Objects.equals(evenementId, that.evenementId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(jeuId, evenementId);
    }
}
