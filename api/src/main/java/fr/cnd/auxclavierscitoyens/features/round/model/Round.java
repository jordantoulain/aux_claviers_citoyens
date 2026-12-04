package fr.cnd.auxclavierscitoyens.features.round.model;

import fr.cnd.auxclavierscitoyens.features.match.model.Match;
import fr.cnd.auxclavierscitoyens.features.tournoi.model.Tournoi;
import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Entité JPA représentant un round rattaché à un {@link Tournoi}.
 */
@Entity
@Table(name = "round")
public class Round {

    @Id
    private UUID id;

    @Column(nullable = false)
    private int numero;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_tournoi", nullable = false)
    private Tournoi tournoi;

    @OneToMany(mappedBy = "round", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("numero ASC")
    private List<Match> matches = new ArrayList<>();

    /**
     * Constructeur JPA.
     */
    public Round() {
    }

    /**
     * Crée un round.
     *
     * @param id      identifiant UUID optionnel (généré automatiquement si {@code null})
     * @param numero  numéro du round
     * @param tournoi tournoi parent
     */
    public Round(UUID id, int numero, Tournoi tournoi) {
        this.id = id;
        this.numero = numero;
        this.tournoi = tournoi;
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
     * @return numéro du round
     */
    public int getNumero() {
        return numero;
    }

    /**
     * @param numero numéro du round
     */
    public void setNumero(int numero) {
        this.numero = numero;
    }

    /**
     * @return tournoi associé
     */
    public Tournoi getTournoi() {
        return tournoi;
    }

    /**
     * @param tournoi tournoi associé
     */
    public void setTournoi(Tournoi tournoi) {
        this.tournoi = tournoi;
    }

    /**
     * @return matchs du round
     */
    public List<Match> getMatches() {
        return matches;
    }

    /**
     * @param matches matchs du round
     */
    public void setMatches(List<Match> matches) {
        this.matches = matches;
    }
}
