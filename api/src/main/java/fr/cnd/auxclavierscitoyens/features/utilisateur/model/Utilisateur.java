package fr.cnd.auxclavierscitoyens.features.utilisateur.model;

import fr.cnd.auxclavierscitoyens.features.catalogue.model.SourceCatalogue;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/**
 * Entité JPA représentant un compte administrateur.
 */
@Entity
@Table(name = "utilisateur")
public class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 255)
    private String email;

    @Column(name = "mot_de_passe", nullable = false, length = 255)
    private String motDePasse;

    @Column(length = 120)
    private String nom;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_catalogue", nullable = false, length = 20)
    private SourceCatalogue sourceCatalogue = SourceCatalogue.STEAM;

    /**
     * Constructeur JPA.
     */
    public Utilisateur() {
    }

    /**
     * Crée un utilisateur.
     *
     * @param email      e-mail unique
     * @param motDePasse mot de passe haché
     * @param nom        nom d'affichage
     */
    public Utilisateur(String email, String motDePasse, String nom) {
        this.email = email;
        this.motDePasse = motDePasse;
        this.nom = nom;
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
     * @return adresse e-mail
     */
    public String getEmail() {
        return email;
    }

    /**
     * @param email adresse e-mail
     */
    public void setEmail(String email) {
        this.email = email;
    }

    /**
     * @return mot de passe haché
     */
    public String getMotDePasse() {
        return motDePasse;
    }

    /**
     * @param motDePasse mot de passe haché
     */
    public void setMotDePasse(String motDePasse) {
        this.motDePasse = motDePasse;
    }

    /**
     * @return nom d'affichage
     */
    public String getNom() {
        return nom;
    }

    /**
     * @param nom nom d'affichage
     */
    public void setNom(String nom) {
        this.nom = nom;
    }

    /**
     * @return base de données de jeux choisie pour la recherche
     */
    public SourceCatalogue getSourceCatalogue() {
        return sourceCatalogue;
    }

    /**
     * @param sourceCatalogue base de données de jeux choisie pour la recherche
     */
    public void setSourceCatalogue(SourceCatalogue sourceCatalogue) {
        this.sourceCatalogue = sourceCatalogue;
    }
}
