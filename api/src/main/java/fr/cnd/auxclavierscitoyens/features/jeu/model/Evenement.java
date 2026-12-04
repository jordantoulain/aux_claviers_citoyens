package fr.cnd.auxclavierscitoyens.features.jeu.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/**
 * Entité JPA représentant un évènement de jeu (ex. victoire, nul, bonus).
 */
@Entity
@Table(name = "evenement")
public class Evenement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 150)
    private String libelle;

    /**
     * Constructeur JPA.
     */
    public Evenement() {
    }

    /**
     * Crée un évènement.
     *
     * @param libelle libellé de l'évènement
     */
    public Evenement(String libelle) {
        this.libelle = libelle;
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
     * @return libellé
     */
    public String getLibelle() {
        return libelle;
    }

    /**
     * @param libelle libellé
     */
    public void setLibelle(String libelle) {
        this.libelle = libelle;
    }
}
