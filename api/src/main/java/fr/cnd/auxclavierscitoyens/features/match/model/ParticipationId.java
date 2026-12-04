package fr.cnd.auxclavierscitoyens.features.match.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/**
 * Clé composite de l'association {@code participer} ({@code id_match}, {@code id_equipe}).
 */
@Embeddable
public class ParticipationId implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Column(name = "id_match")
    private UUID matchId;

    @Column(name = "id_equipe")
    private UUID equipeId;

    /**
     * Constructeur JPA.
     */
    public ParticipationId() {
    }

    /**
     * Construit une clé de participation.
     *
     * @param matchId  identifiant du match
     * @param equipeId identifiant de l'équipe
     */
    public ParticipationId(UUID matchId, UUID equipeId) {
        this.matchId = matchId;
        this.equipeId = equipeId;
    }

    /**
     * @return identifiant du match
     */
    public UUID getMatchId() {
        return matchId;
    }

    /**
     * @param matchId identifiant du match
     */
    public void setMatchId(UUID matchId) {
        this.matchId = matchId;
    }

    /**
     * @return identifiant de l'équipe
     */
    public UUID getEquipeId() {
        return equipeId;
    }

    /**
     * @param equipeId identifiant de l'équipe
     */
    public void setEquipeId(UUID equipeId) {
        this.equipeId = equipeId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ParticipationId that)) {
            return false;
        }
        return Objects.equals(matchId, that.matchId) && Objects.equals(equipeId, that.equipeId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(matchId, equipeId);
    }
}
