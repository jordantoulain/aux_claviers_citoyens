package fr.cnd.auxclavierscitoyens.features.joueur.model;

import fr.cnd.auxclavierscitoyens.features.equipe.model.Equipe;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Entité JPA représentant un joueur conservé en base indépendamment des tournois.
 */
@Entity
@Table(name = "joueur")
public class Joueur {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 100)
    private String tagname;

    @Column(name = "url_avatar", length = 500)
    private String urlAvatar;

    @ManyToMany(mappedBy = "joueurs")
    private Set<Equipe> equipes = new HashSet<>();

    /**
     * Constructeur JPA.
     */
    public Joueur() {
    }

    /**
     * Crée un joueur.
     *
     * @param tagname   pseudonyme du joueur
     * @param urlAvatar URL de son avatar
     */
    public Joueur(String tagname, String urlAvatar) {
        this.tagname = tagname;
        this.urlAvatar = urlAvatar;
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
     * @return pseudonyme du joueur
     */
    public String getTagname() {
        return tagname;
    }

    /**
     * @param tagname pseudonyme du joueur
     */
    public void setTagname(String tagname) {
        this.tagname = tagname;
    }

    /**
     * @return URL de l'avatar
     */
    public String getUrlAvatar() {
        return urlAvatar;
    }

    /**
     * @param urlAvatar URL de l'avatar
     */
    public void setUrlAvatar(String urlAvatar) {
        this.urlAvatar = urlAvatar;
    }

    /**
     * @return équipes auxquelles appartient le joueur
     */
    public Set<Equipe> getEquipes() {
        return equipes;
    }

    /**
     * @param equipes équipes associées
     */
    public void setEquipes(Set<Equipe> equipes) {
        this.equipes = equipes;
    }
}
