package fr.cnd.auxclavierscitoyens.features.auth.service;

import fr.cnd.auxclavierscitoyens.common.BusinessRuleException;
import fr.cnd.auxclavierscitoyens.common.SecretCipher;
import fr.cnd.auxclavierscitoyens.features.auth.dto.TotpCodesSecoursResponseDto;
import fr.cnd.auxclavierscitoyens.features.auth.dto.TotpInitialisationResponseDto;
import fr.cnd.auxclavierscitoyens.features.utilisateur.model.Utilisateur;
import fr.cnd.auxclavierscitoyens.features.utilisateur.repository.UtilisateurRepository;
import fr.cnd.auxclavierscitoyens.features.utilisateur.service.UtilisateurService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.OptionalLong;
import java.util.UUID;

/**
 * Gestion de la double authentification TOTP d'un compte : enrôlement, activation,
 * désactivation, codes de secours et vérification du second facteur à la connexion.
 */
@Service
public class DoubleAuthentificationService {

    /** Nombre de codes de secours générés. */
    public static final int NB_CODES_SECOURS = 10;

    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 10;

    private final UtilisateurService utilisateurService;
    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final TotpService totpService;
    private final SecretCipher cipher;
    private final PolitiqueDoubleAuthentification politique;
    private final String issuer;
    private final SecureRandom random = new SecureRandom();

    /**
     * Initialise le service.
     *
     * @param utilisateurService    service utilisateur
     * @param utilisateurRepository dépôt utilisateur
     * @param passwordEncoder       encodeur de mots de passe
     * @param totpService           calcul des codes TOTP
     * @param cipher                chiffrement des secrets
     * @param politique             politique de double authentification obligatoire
     * @param issuer                nom du service affiché dans l'application d'authentification
     */
    public DoubleAuthentificationService(
            UtilisateurService utilisateurService,
            UtilisateurRepository utilisateurRepository,
            PasswordEncoder passwordEncoder,
            TotpService totpService,
            SecretCipher cipher,
            PolitiqueDoubleAuthentification politique,
            @Value("${app.security.totp.issuer:Aux claviers citoyens}") String issuer) {
        this.utilisateurService = utilisateurService;
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
        this.totpService = totpService;
        this.cipher = cipher;
        this.politique = politique;
        this.issuer = issuer;
    }

    /**
     * Démarre l'enrôlement : génère un secret, en attente de confirmation par un premier code.
     *
     * @param userId     compte connecté
     * @param motDePasse mot de passe actuel (ré-authentification)
     * @return secret, URI et QR code à scanner
     */
    @Transactional
    public TotpInitialisationResponseDto initialiser(UUID userId, String motDePasse) {
        if (!cipher.isConfigured()) {
            throw new BusinessRuleException("La double authentification n'est pas configurée sur le serveur "
                    + "(APP_ENCRYPTION_KEY manquante).");
        }
        Utilisateur utilisateur = utilisateurService.findEntityById(userId);
        verifierMotDePasse(utilisateur, motDePasse);
        if (utilisateur.isTotpActive()) {
            throw new BusinessRuleException("La double authentification est déjà activée.");
        }
        String secret = totpService.generateSecret();
        utilisateur.setTotpSecretEnAttente(cipher.encrypt(secret));
        utilisateurRepository.save(utilisateur);
        String uri = totpService.otpauthUri(issuer, utilisateur.getEmail(), secret);
        return new TotpInitialisationResponseDto(formatSecret(secret), uri, QrCodeSvg.dataUri(uri));
    }

    /**
     * Active la double authentification après vérification d'un premier code.
     *
     * @param userId compte connecté
     * @param code   code TOTP affiché par l'application
     * @return codes de secours, affichés une seule fois
     */
    @Transactional
    public TotpCodesSecoursResponseDto activer(UUID userId, String code) {
        Utilisateur utilisateur = utilisateurService.findEntityById(userId);
        if (utilisateur.isTotpActive()) {
            throw new BusinessRuleException("La double authentification est déjà activée.");
        }
        if (utilisateur.getTotpSecretEnAttente() == null) {
            throw new BusinessRuleException("Aucune activation en cours : recommencez l'initialisation.");
        }
        String secret = cipher.decrypt(utilisateur.getTotpSecretEnAttente());
        OptionalLong step = totpService.verify(secret, normaliserTotp(code), null);
        if (step.isEmpty()) {
            throw new BusinessRuleException("Code invalide. Vérifiez l'heure de votre appareil et réessayez.");
        }
        utilisateur.setTotpSecret(utilisateur.getTotpSecretEnAttente());
        utilisateur.setTotpSecretEnAttente(null);
        utilisateur.setTotpDernierPas(step.getAsLong());
        utilisateur.setTotpActive(true);
        List<String> codes = remplacerCodesSecours(utilisateur);
        utilisateurRepository.save(utilisateur);
        return new TotpCodesSecoursResponseDto(codes);
    }

    /**
     * Désactive la double authentification (refusé lorsqu'elle est obligatoire).
     *
     * @param userId     compte connecté
     * @param motDePasse mot de passe actuel
     * @param code       code TOTP ou code de secours
     */
    @Transactional
    public void desactiver(UUID userId, String motDePasse, String code) {
        if (politique.isObligatoire()) {
            throw new BusinessRuleException(
                    "La double authentification est obligatoire et ne peut pas être désactivée.");
        }
        Utilisateur utilisateur = utilisateurService.findEntityById(userId);
        verifierMotDePasse(utilisateur, motDePasse);
        if (!utilisateur.isTotpActive()) {
            throw new BusinessRuleException("La double authentification n'est pas activée.");
        }
        if (!verifierSecondFacteur(utilisateur, code)) {
            throw new BusinessRuleException("Code de vérification invalide.");
        }
        utilisateur.setTotpActive(false);
        utilisateur.setTotpSecret(null);
        utilisateur.setTotpSecretEnAttente(null);
        utilisateur.setTotpDernierPas(null);
        utilisateur.getCodesSecours().clear();
        utilisateurRepository.save(utilisateur);
    }

    /**
     * Remplace les codes de secours (les anciens deviennent invalides).
     *
     * @param userId compte connecté
     * @param code   code TOTP courant
     * @return nouveaux codes de secours
     */
    @Transactional
    public TotpCodesSecoursResponseDto regenererCodesSecours(UUID userId, String code) {
        Utilisateur utilisateur = utilisateurService.findEntityById(userId);
        if (!utilisateur.isTotpActive()) {
            throw new BusinessRuleException("La double authentification n'est pas activée.");
        }
        String normalise = normaliserTotp(code);
        if (!TotpService.isTotpFormat(normalise) || !verifierSecondFacteur(utilisateur, normalise)) {
            throw new BusinessRuleException("Code de vérification invalide.");
        }
        List<String> codes = remplacerCodesSecours(utilisateur);
        utilisateurRepository.save(utilisateur);
        return new TotpCodesSecoursResponseDto(codes);
    }

    /**
     * Vérifie le second facteur d'un compte : code TOTP (non rejoué) ou code de secours
     * (consommé). L'entité est modifiée en conséquence, l'appelant doit la sauvegarder
     * dans la même transaction.
     *
     * @param utilisateur compte dont la double authentification est active
     * @param code        code saisi
     * @return {@code true} si le code est valide
     */
    public boolean verifierSecondFacteur(Utilisateur utilisateur, String code) {
        if (!utilisateur.isTotpActive() || utilisateur.getTotpSecret() == null || code == null) {
            return false;
        }
        String totp = normaliserTotp(code);
        if (TotpService.isTotpFormat(totp)) {
            String secret = cipher.decrypt(utilisateur.getTotpSecret());
            OptionalLong step = totpService.verify(secret, totp, utilisateur.getTotpDernierPas());
            if (step.isPresent()) {
                utilisateur.setTotpDernierPas(step.getAsLong());
                return true;
            }
            return false;
        }
        String recovery = normaliserCodeSecours(code);
        if (recovery.length() != CODE_LENGTH) {
            return false;
        }
        return utilisateur.getCodesSecours().remove(sha256(recovery));
    }

    private void verifierMotDePasse(Utilisateur utilisateur, String motDePasse) {
        if (motDePasse == null || !passwordEncoder.matches(motDePasse, utilisateur.getMotDePasse())) {
            throw new BusinessRuleException("Le mot de passe est incorrect.");
        }
    }

    private List<String> remplacerCodesSecours(Utilisateur utilisateur) {
        List<String> codes = new ArrayList<>();
        utilisateur.getCodesSecours().clear();
        for (int i = 0; i < NB_CODES_SECOURS; i++) {
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < CODE_LENGTH; j++) {
                sb.append(CODE_ALPHABET.charAt(random.nextInt(CODE_ALPHABET.length())));
            }
            String code = sb.toString();
            utilisateur.getCodesSecours().add(sha256(code));
            codes.add(code.substring(0, 5) + "-" + code.substring(5));
        }
        return codes;
    }

    private static String normaliserTotp(String code) {
        if (code == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        code.chars().filter(c -> c != ' ').forEach(c -> sb.append((char) c));
        return sb.toString();
    }

    private static String normaliserCodeSecours(String code) {
        StringBuilder sb = new StringBuilder();
        code.toUpperCase(Locale.ROOT).chars()
                .filter(c -> c != ' ' && c != '-')
                .forEach(c -> sb.append((char) c));
        return sb.toString();
    }

    private static String formatSecret(String secret) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < secret.length(); i += 4) {
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(secret, i, Math.min(secret.length(), i + 4));
        }
        return sb.toString();
    }

    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 indisponible.", ex);
        }
    }
}
