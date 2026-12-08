package fr.cnd.auxclavierscitoyens.features.auth.service;

import fr.cnd.auxclavierscitoyens.common.BusinessRuleException;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Politique de mot de passe alignée sur les recommandations de l'ANSSI
 * (guide « Recommandations relatives à l'authentification multifacteur et aux mots de passe »)
 * et de la CNIL (délibération n° 2022-100) pour un mot de passe protégé par limitation des tentatives :
 * <ul>
 *     <li>12 caractères minimum, 128 maximum (les phrases de passe longues sont acceptées) ;</li>
 *     <li>au moins une majuscule, une minuscule, un chiffre et un caractère spécial ;</li>
 *     <li>pas plus de 3 caractères identiques consécutifs ;</li>
 *     <li>ne contient ni l'adresse e-mail ni le nom de l'utilisateur ;</li>
 *     <li>n'est pas dérivé d'un mot de passe courant.</li>
 * </ul>
 * Aucune expiration périodique n'est imposée, conformément à l'ANSSI : le changement n'est exigé
 * qu'en cas de compromission.
 */
@Component
public class PasswordPolicy {

    /** Longueur minimale (en caractères Unicode). */
    public static final int MIN_LENGTH = 12;

    /** Longueur maximale (en caractères Unicode). */
    public static final int MAX_LENGTH = 128;

    private static final int MAX_REPEAT = 3;
    private static final int MIN_IDENTIFIER_LENGTH = 3;

    /** Bases de mots de passe parmi les plus utilisés, une fois chiffres et symboles retirés. */
    private static final Set<String> COMMON_BASES = Set.of(
            "password", "passwd", "passwrd", "psswrd", "pssword", "motdepasse", "motpasse", "mdp",
            "azerty", "azertyuiop", "qwerty", "qwertyuiop", "abcdef", "abcdefgh", "abc",
            "admin", "administrateur", "administrator", "root", "toor", "user", "utilisateur",
            "login", "secret", "changeme", "letmein", "welcome", "bienvenue", "bonjour", "soleil",
            "iloveyou", "jetaime", "doudou", "chouchou", "loulou", "marseille", "paris", "france",
            "test", "demo", "default", "master", "dragon", "monkey", "football", "superman",
            "auxclavierscitoyens", "claviers", "citoyens", "tournoi", "cnd");

    /**
     * Vérifie un nouveau mot de passe.
     *
     * @param password mot de passe en clair
     * @param email    adresse e-mail du compte (peut être {@code null})
     * @param nom      nom d'affichage du compte (peut être {@code null})
     * @throws BusinessRuleException si une ou plusieurs règles ne sont pas respectées
     */
    public void validate(String password, String email, String nom) {
        List<String> erreurs = violations(password, email, nom);
        if (!erreurs.isEmpty()) {
            throw new BusinessRuleException("Le mot de passe ne respecte pas la politique de sécurité : "
                    + String.join(" ; ", erreurs) + ".");
        }
    }

    /**
     * Liste les règles non respectées.
     *
     * @param password mot de passe en clair
     * @param email    adresse e-mail du compte (peut être {@code null})
     * @param nom      nom d'affichage du compte (peut être {@code null})
     * @return messages des règles non respectées (vide si conforme)
     */
    public List<String> violations(String password, String email, String nom) {
        List<String> erreurs = new ArrayList<>();
        if (password == null || password.isEmpty()) {
            erreurs.add("le mot de passe est obligatoire");
            return erreurs;
        }
        int length = password.codePointCount(0, password.length());
        if (length < MIN_LENGTH) {
            erreurs.add("au moins " + MIN_LENGTH + " caractères");
        }
        if (length > MAX_LENGTH) {
            erreurs.add("au plus " + MAX_LENGTH + " caractères");
        }
        boolean upper = password.codePoints().anyMatch(Character::isUpperCase);
        boolean lower = password.codePoints().anyMatch(Character::isLowerCase);
        boolean digit = password.codePoints().anyMatch(Character::isDigit);
        boolean special = password.codePoints().anyMatch(cp -> !Character.isLetterOrDigit(cp));
        if (!(upper && lower && digit && special)) {
            erreurs.add("au moins une majuscule, une minuscule, un chiffre et un caractère spécial");
        }
        if (hasLongRepeat(password)) {
            erreurs.add("pas plus de " + MAX_REPEAT + " caractères identiques consécutifs");
        }

        String lowerPassword = password.toLowerCase(Locale.ROOT);
        if (email != null) {
            String localPart = email.toLowerCase(Locale.ROOT);
            int at = localPart.indexOf('@');
            if (at >= 0) {
                localPart = localPart.substring(0, at);
            }
            if (localPart.length() >= MIN_IDENTIFIER_LENGTH && lowerPassword.contains(localPart)) {
                erreurs.add("ne doit pas contenir votre adresse e-mail");
            }
        }
        if (nom != null) {
            for (String mot : letterWords(nom.toLowerCase(Locale.ROOT))) {
                if (mot.length() >= MIN_IDENTIFIER_LENGTH && lowerPassword.contains(mot)) {
                    erreurs.add("ne doit pas contenir votre nom");
                    break;
                }
            }
        }
        if (COMMON_BASES.contains(lettersOnly(lowerPassword))) {
            erreurs.add("ne doit pas être dérivé d'un mot de passe courant");
        }
        return erreurs;
    }

    private static boolean hasLongRepeat(String password) {
        int[] cps = password.codePoints().toArray();
        int run = 1;
        for (int i = 1; i < cps.length; i++) {
            run = cps[i] == cps[i - 1] ? run + 1 : 1;
            if (run > MAX_REPEAT) {
                return true;
            }
        }
        return false;
    }

    private static String lettersOnly(String value) {
        StringBuilder sb = new StringBuilder();
        value.codePoints().filter(Character::isLetter).forEach(sb::appendCodePoint);
        return sb.toString();
    }

    private static List<String> letterWords(String value) {
        List<String> mots = new ArrayList<>();
        StringBuilder courant = new StringBuilder();
        value.codePoints().forEach(cp -> {
            if (Character.isLetter(cp)) {
                courant.appendCodePoint(cp);
            } else if (!courant.isEmpty()) {
                mots.add(courant.toString());
                courant.setLength(0);
            }
        });
        if (!courant.isEmpty()) {
            mots.add(courant.toString());
        }
        return mots;
    }
}
