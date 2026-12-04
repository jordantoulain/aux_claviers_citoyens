package fr.cnd.auxclavierscitoyens.features.match.model;

import fr.cnd.auxclavierscitoyens.features.round.model.Round;
import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Entité JPA représentant un match au sein d'un {@link Round}.
 */
@Entity
@Table(name = "matchs")
public class Match {

    @Id
    private UUID id;

    @Column(nullable = false)
    private int numero;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_round", nullable = false)
    private Round round;

    @OneToMany(mappedBy = "match", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Participation> participations = new ArrayList<>();

    /**
     * Constructeur JPA.
     */
    public Match() {
    }

    /**
     * Crée un match dans un round.
     *
     * @param id     identifiant UUID optionnel
     * @param numero numéro du match
     * @param round  round parent
     */
    public Match(UUID id, int numero, Round round) {
        this.id = id;
        this.numero = numero;
        this.round = round;
    }

    /**
     * Génère un UUID si aucun identifiant n'a été fourni avant la persistance.
     */
    @PrePersist
    public void ensureId() {
        if (this.id == null) {
            this.id = UUID.randomUUID();
        }
    }

    /**
     * @return identifiant UUID
     */
    public UUID getId() {
        return id;
    }

    /**
     * @param id identifiant UUID
     */
    public void setId(UUID id) {
        this.id = id;
    }

    /**
     * @return numéro du match
     */
    public int getNumero() {
        return numero;
    }

    /**
     * @param numero numéro du match
     */
    public void setNumero(int numero) {
        this.numero = numero;
    }

    /**
     * @return round parent
     */
    public Round getRound() {
        return round;
    }

    /**
     * @param round round parent
     */
    public void setRound(Round round) {
        this.round = round;
    }

    /**
     * @return participations des équipes
     */
    public List<Participation> getParticipations() {
        return participations;
    }

    /**
     * @param participations participations des équipes
     */
    public void setParticipations(List<Participation> participations) {
        this.participations = participations;
    }
}
