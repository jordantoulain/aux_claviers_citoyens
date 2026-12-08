package fr.cnd.auxclavierscitoyens.features.catalogue.dto;

/**
 * État d'une clé API (la valeur n'est jamais renvoyée).
 *
 * @param champ     nom du champ à envoyer pour la modifier
 * @param libelle   libellé affiché
 * @param configure {@code true} si une valeur est disponible
 * @param origine   {@code ADMINISTRATION} (saisie dans l'interface), {@code ENVIRONNEMENT}
 *                  (variable d'environnement) ou {@code null}
 * @param apercu    4 derniers caractères masqués (ex. {@code ••••a1b2}), ou {@code null}
 */
public record CleApiChampDto(String champ, String libelle, boolean configure, String origine, String apercu) {
}
