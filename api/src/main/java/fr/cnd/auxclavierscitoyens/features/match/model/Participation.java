package fr.cnd.auxclavierscitoyens.features.match.model;

import fr.cnd.auxclavierscitoyens.features.equipe.model.Equipe;
import jakarta.persistence.*;

/**
 * Entité JPA modélisant la participation d'une {@link Equipe} à un {@link Match} avec son score.
 */
@Entity
@Table(name = "participer")
public class Participation {

    @EmbeddedId
    private ParticipationId id = new ParticipationId();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("matchId")
    @JoinColumn(name = "id_match", nullable = false)
    private Match match;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("equipeId")
    @JoinColumn(name = "id_equipe", nullable = false)
    private Equipe equipe;

    @Column(nullable = false)
    private int score;

    /**
     * Constructeur JPA.
     */
    public Participation() {
    }

    /**
     * Crée une participation avec un score initial.
     *
     * @param match  match concerné
     * @param equipe équipe participante
     * @param score  score initial
     */
    public Participation(Match match, Equipe equipe, int score) {
        this.match = match;
        this.equipe = equipe;
        this.score = score;
        this.id = new ParticipationId(match.getId(), equipe.getId());
    }

    /**
     * @return clé composite
     */
    public ParticipationId getId() {
        return id;
    }

    /**
     * @param id clé composite
     */
    public void setId(ParticipationId id) {
        this.id = id;
    }

    /**
     * @return match associé
     */
    public Match getMatch() {
        return match;
    }

    /**
     * @param match match associé
     */
    public void setMatch(Match match) {
        this.match = match;
    }

    /**
     * @return équipe participante
     */
    public Equipe getEquipe() {
        return equipe;
    }

    /**
     * @param equipe équipe participante
     */
    public void setEquipe(Equipe equipe) {
        this.equipe = equipe;
    }

    /**
     * @return score de l'équipe dans ce match
     */
    public int getScore() {
        return score;
    }

    /**
     * @param score score de l'équipe dans ce match
     */
    public void setScore(int score) {
        this.score = score;
    }
}
