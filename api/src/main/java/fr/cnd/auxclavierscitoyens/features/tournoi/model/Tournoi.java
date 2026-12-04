package fr.cnd.auxclavierscitoyens.features.tournoi.model;

import fr.cnd.auxclavierscitoyens.features.equipe.model.Equipe;
import fr.cnd.auxclavierscitoyens.features.jeu.model.Jeu;
import fr.cnd.auxclavierscitoyens.features.round.model.Round;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Entité JPA représentant un tournoi e-sport autour d'un {@link Jeu}.
 */
@Entity
@Table(name = "tournoi")
public class Tournoi {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 150)
    private String nom;

    @Column(nullable = false)
    private boolean statut;

    @Column(name = "date_debut")
    private LocalDate dateDebut;

    @Column(name = "date_fin")
    private LocalDate dateFin;

    @Column(name = "nb_equipes", nullable = false)
    private int nbEquipes;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_jeu", nullable = false)
    private Jeu jeu;

    @OneToMany(mappedBy = "tournoi", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Equipe> equipes = new ArrayList<>();

    @OneToMany(mappedBy = "tournoi", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("numero ASC")
    private List<Round> rounds = new ArrayList<>();

    /**
     * Constructeur JPA.
     */
    public Tournoi() {
    }

    /**
     * Crée un tournoi.
     *
     * @param nom       nom du tournoi
     * @param statut    état actif ou inactif
     * @param dateDebut date de début
     * @param dateFin   date de fin
     * @param nbEquipes capacité maximale d'équipes (supérieure ou égale à 2)
     * @param jeu       jeu concerné
     */
    public Tournoi(String nom, boolean statut, LocalDate dateDebut, LocalDate dateFin, int nbEquipes, Jeu jeu) {
        this.nom = nom;
        this.statut = statut;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.nbEquipes = nbEquipes;
        this.jeu = jeu;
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
     * @return nom du tournoi
     */
    public String getNom() {
        return nom;
    }

    /**
     * @param nom nom du tournoi
     */
    public void setNom(String nom) {
        this.nom = nom;
    }

    /**
     * @return {@code true} si le tournoi est actif
     */
    public boolean isStatut() {
        return statut;
    }

    /**
     * @param statut état actif/inactif
     */
    public void setStatut(boolean statut) {
        this.statut = statut;
    }

    /**
     * @return date de début
     */
    public LocalDate getDateDebut() {
        return dateDebut;
    }

    /**
     * @param dateDebut date de début
     */
    public void setDateDebut(LocalDate dateDebut) {
        this.dateDebut = dateDebut;
    }

    /**
     * @return date de fin
     */
    public LocalDate getDateFin() {
        return dateFin;
    }

    /**
     * @param dateFin date de fin
     */
    public void setDateFin(LocalDate dateFin) {
        this.dateFin = dateFin;
    }

    /**
     * @return nombre maximal d'équipes
     */
    public int getNbEquipes() {
        return nbEquipes;
    }

    /**
     * @param nbEquipes nombre maximal d'équipes
     */
    public void setNbEquipes(int nbEquipes) {
        this.nbEquipes = nbEquipes;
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
     * @return équipes inscrites
     */
    public List<Equipe> getEquipes() {
        return equipes;
    }

    /**
     * @param equipes équipes inscrites
     */
    public void setEquipes(List<Equipe> equipes) {
        this.equipes = equipes;
    }

    /**
     * @return rounds du tournoi
     */
    public List<Round> getRounds() {
        return rounds;
    }

    /**
     * @param rounds rounds du tournoi
     */
    public void setRounds(List<Round> rounds) {
        this.rounds = rounds;
    }
}
