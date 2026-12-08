package fr.cnd.auxclavierscitoyens.features.catalogue.service;

import fr.cnd.auxclavierscitoyens.common.BusinessRuleException;
import fr.cnd.auxclavierscitoyens.common.SecretCipher;
import fr.cnd.auxclavierscitoyens.features.catalogue.dto.CleApiChampDto;
import fr.cnd.auxclavierscitoyens.features.catalogue.dto.CleApiSourceDto;
import fr.cnd.auxclavierscitoyens.features.catalogue.model.CleCatalogue;
import fr.cnd.auxclavierscitoyens.features.catalogue.model.ParametreCatalogue;
import fr.cnd.auxclavierscitoyens.features.catalogue.model.SourceCatalogue;
import fr.cnd.auxclavierscitoyens.features.catalogue.repository.ParametreCatalogueRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Clés API des bases de données de jeux : une valeur saisie dans l'administration (chiffrée en
 * base) est prioritaire sur la variable d'environnement correspondante.
 */
@Service
public class CatalogueCredentialsService implements CatalogueCredentials {

    /** Origine d'une clé saisie dans l'administration. */
    public static final String ORIGINE_ADMINISTRATION = "ADMINISTRATION";

    /** Origine d'une clé fournie par variable d'environnement. */
    public static final String ORIGINE_ENVIRONNEMENT = "ENVIRONNEMENT";

    private static final Logger LOG = LoggerFactory.getLogger(CatalogueCredentialsService.class);
    private static final int APERCU = 4;

    private final ParametreCatalogueRepository repository;
    private final SecretCipher cipher;
    private final Map<CleCatalogue, String> environnement = new EnumMap<>(CleCatalogue.class);

    /**
     * Initialise le service.
     *
     * @param repository        dépôt des clés enregistrées
     * @param cipher            chiffrement des secrets
     * @param rawgApiKey        variable {@code RAWG_API_KEY}
     * @param igdbClientId      variable {@code IGDB_CLIENT_ID}
     * @param igdbClientSecret  variable {@code IGDB_CLIENT_SECRET}
     */
    public CatalogueCredentialsService(
            ParametreCatalogueRepository repository,
            SecretCipher cipher,
            @Value("${app.catalogue.rawg.api-key:}") String rawgApiKey,
            @Value("${app.catalogue.igdb.client-id:}") String igdbClientId,
            @Value("${app.catalogue.igdb.client-secret:}") String igdbClientSecret) {
        this.repository = repository;
        this.cipher = cipher;
        environnement.put(CleCatalogue.RAWG_API_KEY, trim(rawgApiKey));
        environnement.put(CleCatalogue.IGDB_CLIENT_ID, trim(igdbClientId));
        environnement.put(CleCatalogue.IGDB_CLIENT_SECRET, trim(igdbClientSecret));
    }

    @Override
    @Transactional(readOnly = true)
    public String valeur(CleCatalogue cle) {
        return valeurAdministration(cle).orElse(environnement.get(cle));
    }

    /**
     * @return {@code true} si les clés saisies dans l'administration peuvent être chiffrées
     */
    public boolean saisiePossible() {
        return cipher.isConfigured();
    }

    /**
     * @return état des clés de chaque source qui en exige (sans jamais exposer les valeurs)
     */
    @Transactional(readOnly = true)
    public List<CleApiSourceDto> etat() {
        List<CleApiSourceDto> sources = new ArrayList<>();
        for (SourceCatalogue source : SourceCatalogue.values()) {
            List<CleCatalogue> cles = CleCatalogue.pour(source);
            if (cles.isEmpty()) {
                continue;
            }
            List<CleApiChampDto> champs = new ArrayList<>();
            for (CleCatalogue cle : cles) {
                Optional<String> admin = valeurAdministration(cle);
                String valeur = admin.orElse(environnement.get(cle));
                String origine = admin.isPresent() ? ORIGINE_ADMINISTRATION
                        : valeur.isEmpty() ? null : ORIGINE_ENVIRONNEMENT;
                champs.add(new CleApiChampDto(cle.getChamp(), cle.getLibelle(), !valeur.isEmpty(), origine,
                        apercu(valeur)));
            }
            boolean disponible = champs.stream().allMatch(CleApiChampDto::configure);
            sources.add(new CleApiSourceDto(source, source.getLibelle(), disponible, champs));
        }
        return sources;
    }

    /**
     * Enregistre (chiffrées) les clés d'une source. Un champ absent ou vide conserve la valeur actuelle.
     *
     * @param source  source concernée
     * @param valeurs valeurs par nom de champ
     * @throws BusinessRuleException si la source n'utilise pas de clé, si un champ est inconnu,
     *                               si une valeur est invalide ou si le chiffrement n'est pas configuré
     */
    @Transactional
    public void enregistrer(SourceCatalogue source, Map<String, String> valeurs) {
        List<CleCatalogue> cles = clesRequises(source);
        if (!cipher.isConfigured()) {
            throw new BusinessRuleException("La saisie des clés API n'est pas disponible : "
                    + "APP_ENCRYPTION_KEY n'est pas configurée sur le serveur.");
        }
        for (String champ : valeurs.keySet()) {
            if (cles.stream().noneMatch(c -> c.getChamp().equals(champ))) {
                throw new BusinessRuleException("Champ inconnu pour " + source.getLibelle() + " : " + champ + ".");
            }
        }
        boolean auMoinsUne = false;
        for (CleCatalogue cle : cles) {
            String valeur = trim(valeurs.get(cle.getChamp()));
            if (valeur.isEmpty()) {
                continue;
            }
            verifierFormat(cle, valeur);
            String chiffree = cipher.encrypt(valeur);
            ParametreCatalogue parametre = repository.findById(cle.name())
                    .map(p -> {
                        p.setValeurChiffree(chiffree);
                        return p;
                    })
                    .orElseGet(() -> new ParametreCatalogue(cle, chiffree));
            repository.save(parametre);
            auMoinsUne = true;
        }
        if (!auMoinsUne) {
            throw new BusinessRuleException("Aucune clé à enregistrer.");
        }
    }

    /**
     * Supprime les clés saisies dans l'administration pour une source (les variables
     * d'environnement éventuelles s'appliquent à nouveau).
     *
     * @param source source concernée
     */
    @Transactional
    public void supprimer(SourceCatalogue source) {
        for (CleCatalogue cle : clesRequises(source)) {
            repository.deleteById(cle.name());
        }
    }

    private static List<CleCatalogue> clesRequises(SourceCatalogue source) {
        List<CleCatalogue> cles = CleCatalogue.pour(source);
        if (cles.isEmpty()) {
            throw new BusinessRuleException("La source « " + source.getLibelle() + " » ne nécessite pas de clé API.");
        }
        return cles;
    }

    private Optional<String> valeurAdministration(CleCatalogue cle) {
        Optional<ParametreCatalogue> parametre = repository.findById(cle.name());
        if (parametre.isEmpty() || !cipher.isConfigured()) {
            return Optional.empty();
        }
        try {
            return Optional.of(cipher.decrypt(parametre.get().getValeurChiffree()));
        } catch (IllegalStateException ex) {
            // Clé de chiffrement modifiée : la valeur est ignorée plutôt que de bloquer la recherche
            LOG.warn("Clé API {} illisible (APP_ENCRYPTION_KEY modifiée ?) : elle est ignorée.", cle);
            return Optional.empty();
        }
    }

    private static void verifierFormat(CleCatalogue cle, String valeur) {
        boolean imprimable = valeur.chars().allMatch(c -> c > 32 && c < 127);
        if (!imprimable || valeur.length() > 500) {
            throw new BusinessRuleException("Valeur invalide pour « " + cle.getLibelle()
                    + " » : caractères ASCII visibles uniquement, sans espace.");
        }
    }

    private static String apercu(String valeur) {
        if (valeur.isEmpty()) {
            return null;
        }
        if (valeur.length() < 12) {
            return "••••";
        }
        return "••••" + valeur.substring(valeur.length() - APERCU);
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
