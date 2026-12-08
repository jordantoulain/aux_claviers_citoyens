package fr.cnd.auxclavierscitoyens.features.catalogue.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Clé API d'une base de données de jeux saisie depuis l'administration, stockée chiffrée.
 */
@Entity
@Table(name = "parametre_catalogue")
public class ParametreCatalogue {

    @Id
    @Column(name = "cle", length = 50)
    private String cle;

    @Column(name = "valeur_chiffree", nullable = false, length = 2000)
    private String valeurChiffree;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    /**
     * Constructeur requis par JPA.
     */
    protected ParametreCatalogue() {
    }

    /**
     * Crée un paramètre.
     *
     * @param cle            identifiant de la clé
     * @param valeurChiffree valeur chiffrée
     */
    public ParametreCatalogue(CleCatalogue cle, String valeurChiffree) {
        this.cle = cle.name();
        this.valeurChiffree = valeurChiffree;
        this.modifieLe = Instant.now();
    }

    /**
     * @return identifiant de la clé
     */
    public String getCle() {
        return cle;
    }

    /**
     * @return valeur chiffrée
     */
    public String getValeurChiffree() {
        return valeurChiffree;
    }

    /**
     * Remplace la valeur.
     *
     * @param valeurChiffree nouvelle valeur chiffrée
     */
    public void setValeurChiffree(String valeurChiffree) {
        this.valeurChiffree = valeurChiffree;
        this.modifieLe = Instant.now();
    }

    /**
     * @return date de dernière modification
     */
    public Instant getModifieLe() {
        return modifieLe;
    }
}
