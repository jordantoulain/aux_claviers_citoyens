package fr.cnd.auxclavierscitoyens.features.utilisateur.model;

import fr.cnd.auxclavierscitoyens.features.catalogue.model.SourceCatalogue;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Entité JPA représentant un compte du back-office (administrateur ou jury).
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
    @Column(nullable = false, length = 20)
    private RoleUtilisateur role = RoleUtilisateur.ADMIN;

    /** Tournois attribués (comptes jury uniquement), chargés avec le compte pour le contrôle d'accès. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "jury_tournoi", joinColumns = @JoinColumn(name = "id_utilisateur"))
    @Column(name = "id_tournoi", nullable = false)
    private Set<UUID> tournoisAttribues = new HashSet<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "source_catalogue", nullable = false, length = 20)
    private SourceCatalogue sourceCatalogue = SourceCatalogue.STEAM;

    @Column(name = "totp_active", nullable = false)
    private boolean totpActive;

    /** Secret TOTP chiffré (AES-GCM), présent lorsque la double authentification est active. */
    @Column(name = "totp_secret", length = 255)
    private String totpSecret;

    /** Secret TOTP chiffré en attente de confirmation par un premier code. */
    @Column(name = "totp_secret_en_attente", length = 255)
    private String totpSecretEnAttente;

    /** Dernière période TOTP acceptée (protection contre le rejeu d'un code). */
    @Column(name = "totp_dernier_pas")
    private Long totpDernierPas;

    /** Empreintes SHA-256 des codes de secours à usage unique. */
    @ElementCollection
    @CollectionTable(name = "utilisateur_code_secours", joinColumns = @JoinColumn(name = "utilisateur_id"))
    @Column(name = "code_hache", nullable = false, length = 64)
    private Set<String> codesSecours = new HashSet<>();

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
     * @return rôle du compte
     */
    public RoleUtilisateur getRole() {
        return role;
    }

    /**
     * @param role rôle du compte
     */
    public void setRole(RoleUtilisateur role) {
        this.role = role;
    }

    /**
     * @return identifiants des tournois attribués (collection modifiable)
     */
    public Set<UUID> getTournoisAttribues() {
        return tournoisAttribues;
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

    /**
     * @return {@code true} si la double authentification TOTP est active
     */
    public boolean isTotpActive() {
        return totpActive;
    }

    /**
     * @param totpActive état de la double authentification TOTP
     */
    public void setTotpActive(boolean totpActive) {
        this.totpActive = totpActive;
    }

    /**
     * @return secret TOTP chiffré
     */
    public String getTotpSecret() {
        return totpSecret;
    }

    /**
     * @param totpSecret secret TOTP chiffré
     */
    public void setTotpSecret(String totpSecret) {
        this.totpSecret = totpSecret;
    }

    /**
     * @return secret TOTP chiffré en attente de confirmation
     */
    public String getTotpSecretEnAttente() {
        return totpSecretEnAttente;
    }

    /**
     * @param totpSecretEnAttente secret TOTP chiffré en attente de confirmation
     */
    public void setTotpSecretEnAttente(String totpSecretEnAttente) {
        this.totpSecretEnAttente = totpSecretEnAttente;
    }

    /**
     * @return dernière période TOTP acceptée
     */
    public Long getTotpDernierPas() {
        return totpDernierPas;
    }

    /**
     * @param totpDernierPas dernière période TOTP acceptée
     */
    public void setTotpDernierPas(Long totpDernierPas) {
        this.totpDernierPas = totpDernierPas;
    }

    /**
     * @return empreintes des codes de secours restants (collection modifiable)
     */
    public Set<String> getCodesSecours() {
        return codesSecours;
    }
}
