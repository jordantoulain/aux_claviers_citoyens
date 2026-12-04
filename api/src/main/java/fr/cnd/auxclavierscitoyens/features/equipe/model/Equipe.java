package fr.cnd.auxclavierscitoyens.features.equipe.model;

import fr.cnd.auxclavierscitoyens.features.joueur.model.Joueur;
import fr.cnd.auxclavierscitoyens.features.match.model.Participation;
import fr.cnd.auxclavierscitoyens.features.tournoi.model.Tournoi;
import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Entité JPA représentant une équipe inscrite à un {@link Tournoi}.
 */
@Entity
@Table(name = "equipe")
public class Equipe {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 150)
    private String nom;

    @Column(name = "url_image", length = 500)
    private String urlImage;

    @Column(nullable = false)
    private int points;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_tournoi", nullable = false)
    private Tournoi tournoi;

    @ManyToMany
    @JoinTable(
            name = "appartenir",
            joinColumns = @JoinColumn(name = "id_equipe"),
            inverseJoinColumns = @JoinColumn(name = "id_joueur"))
    private Set<Joueur> joueurs = new HashSet<>();

    @OneToMany(mappedBy = "equipe", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Participation> participations = new ArrayList<>();

    /**
     * Constructeur JPA.
     */
    public Equipe() {
    }

    /**
     * Crée une équipe rattachée à un tournoi.
     *
     * @param nom      nom de l'équipe
     * @param urlImage URL du logo
     * @param tournoi  tournoi d'inscription
     */
    public Equipe(String nom, String urlImage, Tournoi tournoi) {
        this.nom = nom;
        this.urlImage = urlImage;
        this.tournoi = tournoi;
        this.points = 0;
    }

    /**
     * Ajoute un joueur à l'équipe.
     *
     * @param joueur joueur à inscrire
     */
    public void ajouterJoueur(Joueur joueur) {
        this.joueurs.add(joueur);
        joueur.getEquipes().add(this);
    }

    /**
     * Retire un joueur de l'équipe.
     *
     * @param joueur joueur à désinscrire
     */
    public void retirerJoueur(Joueur joueur) {
        this.joueurs.remove(joueur);
        joueur.getEquipes().remove(this);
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
     * @return nom de l'équipe
     */
    public String getNom() {
        return nom;
    }

    /**
     * @param nom nom de l'équipe
     */
    public void setNom(String nom) {
        this.nom = nom;
    }

    /**
     * @return URL du logo
     */
    public String getUrlImage() {
        return urlImage;
    }

    /**
     * @param urlImage URL du logo
     */
    public void setUrlImage(String urlImage) {
        this.urlImage = urlImage;
    }

    /**
     * @return points de classement du tournoi
     */
    public int getPoints() {
        return points;
    }

    /**
     * @param points points de classement
     */
    public void setPoints(int points) {
        this.points = points;
    }

    /**
     * @return tournoi d'appartenance
     */
    public Tournoi getTournoi() {
        return tournoi;
    }

    /**
     * @param tournoi tournoi d'appartenance
     */
    public void setTournoi(Tournoi tournoi) {
        this.tournoi = tournoi;
    }

    /**
     * @return joueurs membres de l'équipe
     */
    public Set<Joueur> getJoueurs() {
        return joueurs;
    }

    /**
     * @param joueurs joueurs membres
     */
    public void setJoueurs(Set<Joueur> joueurs) {
        this.joueurs = joueurs;
    }

    /**
     * @return participations aux matchs
     */
    public List<Participation> getParticipations() {
        return participations;
    }

    /**
     * @param participations participations aux matchs
     */
    public void setParticipations(List<Participation> participations) {
        this.participations = participations;
    }
}
