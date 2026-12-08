package fr.cnd.auxclavierscitoyens.features.catalogue.service;

import fr.cnd.auxclavierscitoyens.common.BusinessRuleException;
import fr.cnd.auxclavierscitoyens.features.catalogue.dto.SourceCatalogueDto;
import fr.cnd.auxclavierscitoyens.features.catalogue.model.SourceCatalogue;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Registre des connecteurs de catalogues de jeux disponibles.
 */
@Component
public class CatalogueProviderRegistry {

    private final Map<SourceCatalogue, CatalogueProvider> providers = new EnumMap<>(SourceCatalogue.class);

    /**
     * Initialise le registre avec tous les connecteurs déclarés.
     *
     * @param providers connecteurs injectés par Spring
     */
    public CatalogueProviderRegistry(List<CatalogueProvider> providers) {
        providers.forEach(p -> this.providers.put(p.source(), p));
    }

    /**
     * @return la liste définie des sources, avec leur disponibilité
     */
    public List<SourceCatalogueDto> listSources() {
        return Arrays.stream(SourceCatalogue.values())
                .map(s -> new SourceCatalogueDto(s, s.getLibelle(), isAvailable(s)))
                .toList();
    }

    /**
     * @param source source à vérifier
     * @return {@code true} si un connecteur configuré existe pour cette source
     */
    public boolean isAvailable(SourceCatalogue source) {
        CatalogueProvider provider = providers.get(source);
        return provider != null && provider.isConfigured();
    }

    /**
     * Retourne le connecteur d'une source, s'il est utilisable.
     *
     * @param source source demandée
     * @return connecteur configuré
     * @throws BusinessRuleException si la source n'est pas configurée sur le serveur
     */
    public CatalogueProvider require(SourceCatalogue source) {
        if (!isAvailable(source)) {
            throw new BusinessRuleException("La source « " + source.getLibelle()
                    + " » n'est pas configurée (clé API manquante). "
                    + "Renseignez sa clé dans « Mon profil » ou choisissez une autre source.");
        }
        return providers.get(source);
    }
}
