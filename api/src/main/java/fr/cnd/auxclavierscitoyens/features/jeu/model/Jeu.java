package fr.cnd.auxclavierscitoyens.features.jeu.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Entité JPA représentant un jeu vidéo support d'un tournoi.
 */
@Entity
@Table(name = "jeu")
public class Jeu {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 150)
    private String titre;

    @Column(name = "url_image", length = 500)
    private String urlImage;

    @OneToMany(mappedBy = "jeu", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Bareme> baremes = new ArrayList<>();

    /**
     * Constructeur JPA.
     */
    public Jeu() {
    }

    /**
     * Crée un jeu.
     *
     * @param titre    titre du jeu
     * @param urlImage URL de l'image
     */
    public Jeu(String titre, String urlImage) {
        this.titre = titre;
        this.urlImage = urlImage;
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
     * @return titre du jeu
     */
    public String getTitre() {
        return titre;
    }

    /**
     * @param titre titre du jeu
     */
    public void setTitre(String titre) {
        this.titre = titre;
    }

    /**
     * @return URL de l'image
     */
    public String getUrlImage() {
        return urlImage;
    }

    /**
     * @param urlImage URL de l'image
     */
    public void setUrlImage(String urlImage) {
        this.urlImage = urlImage;
    }

    /**
     * @return liste des barèmes
     */
    public List<Bareme> getBaremes() {
        return baremes;
    }

    /**
     * @param baremes liste des barèmes
     */
    public void setBaremes(List<Bareme> baremes) {
        this.baremes = baremes;
    }
}
