package fr.cnd.auxclavierscitoyens.features.auth.service;

import fr.cnd.auxclavierscitoyens.common.TooManyRequestsException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.convert.DurationStyle;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limite les tentatives de connexion échouées par compte afin de freiner la force brute.
 * <p>
 * Après {@code maxAttempts} échecs dans la fenêtre {@code lockDuration}, le compte est
 * temporairement bloqué pour la durée {@code lockDuration}. Le suivi est conservé en mémoire :
 * il est propre à chaque instance de l'API et remis à zéro au redémarrage.
 */
@Service
public class LoginAttemptService {

    private static final int MAX_TRACKED_KEYS = 10_000;

    private final int maxAttempts;
    private final Duration lockDuration;
    private final Clock clock;
    private final Map<String, Attempts> attemptsByKey = new ConcurrentHashMap<>();

    /**
     * Initialise le service avec la configuration applicative.
     *
     * @param maxAttempts  nombre d'échecs tolérés avant blocage
     * @param lockDuration durée de la fenêtre d'observation et du blocage (ex. {@code 15m}, {@code PT15M})
     */
    @Autowired
    public LoginAttemptService(
            @Value("${app.security.login.max-attempts:5}") int maxAttempts,
            @Value("${app.security.login.lock-duration:15m}") String lockDuration) {
        this(maxAttempts, DurationStyle.detectAndParse(lockDuration), Clock.systemUTC());
    }

    /**
     * Constructeur permettant d'injecter une horloge (tests).
     *
     * @param maxAttempts  nombre d'échecs tolérés avant blocage
     * @param lockDuration durée de la fenêtre d'observation et du blocage
     * @param clock        horloge de référence
     */
    LoginAttemptService(int maxAttempts, Duration lockDuration, Clock clock) {
        this.maxAttempts = maxAttempts;
        this.lockDuration = lockDuration;
        this.clock = clock;
    }

    /**
     * Refuse la tentative si le compte est actuellement bloqué.
     *
     * @param key identifiant normalisé du compte (e-mail)
     * @throws TooManyRequestsException si le compte est bloqué
     */
    public void checkNotBlocked(String key) {
        Attempts attempts = attemptsByKey.get(key);
        if (attempts == null) {
            return;
        }
        Instant now = clock.instant();
        if (attempts.lockedUntil() != null && now.isBefore(attempts.lockedUntil())) {
            throw new TooManyRequestsException(
                    "Trop de tentatives de connexion. Réessayez dans quelques minutes.");
        }
        if (now.isAfter(attempts.windowStart().plus(lockDuration))) {
            attemptsByKey.remove(key);
        }
    }

    /**
     * Enregistre un échec de connexion et bloque le compte au-delà du seuil.
     *
     * @param key identifiant normalisé du compte (e-mail)
     */
    public void recordFailure(String key) {
        if (attemptsByKey.size() >= MAX_TRACKED_KEYS) {
            purgeExpired();
        }
        Instant now = clock.instant();
        attemptsByKey.compute(key, (k, current) -> {
            boolean lockOver = current != null && current.lockedUntil() != null
                    && !now.isBefore(current.lockedUntil());
            if (current == null || lockOver || now.isAfter(current.windowStart().plus(lockDuration))) {
                current = new Attempts(0, now, null);
            }
            int failures = current.failures() + 1;
            Instant lockedUntil = failures >= maxAttempts ? now.plus(lockDuration) : current.lockedUntil();
            return new Attempts(failures, current.windowStart(), lockedUntil);
        });
    }

    /**
     * Réinitialise le compteur après une connexion réussie.
     *
     * @param key identifiant normalisé du compte (e-mail)
     */
    public void recordSuccess(String key) {
        attemptsByKey.remove(key);
    }

    private void purgeExpired() {
        Instant now = clock.instant();
        attemptsByKey.entrySet().removeIf(entry -> {
            Attempts a = entry.getValue();
            boolean windowOver = now.isAfter(a.windowStart().plus(lockDuration));
            boolean lockOver = a.lockedUntil() == null || now.isAfter(a.lockedUntil());
            return windowOver && lockOver;
        });
    }

    private record Attempts(int failures, Instant windowStart, Instant lockedUntil) {
    }
}
