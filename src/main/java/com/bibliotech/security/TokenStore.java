package com.bibliotech.security;

import javax.security.auth.Subject;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registre des tokens EN MÉMOIRE : token -> (userId, expiration).
 * - token = 32 octets aléatoires (SecureRandom), imprévisible ;
 * - durée de vie : 1 heure ;
 * - ConcurrentHashMap : plusieurs requêtes en parallèle peuvent l'utiliser sans problème.
 * Limite (question 5.1) : la table vit dans UNE JVM -> perdue au redémarrage,
 * et non partagée entre plusieurs instances Tomcat.
 */
public final class TokenStore {

    public static final Duration DUREE_VIE = Duration.ofHours(1);

    /** Ce qu'on retient pour chaque token. */
    public record Entree(Long userId, Instant expiration) {
        boolean estExpire() {
            return Instant.now().isAfter(expiration);
        }
    }

    private static final Map<String, Entree> TOKENS = new ConcurrentHashMap<>();
    private static final SecureRandom ALEA = new SecureRandom();

    private TokenStore() {
    }

    /** Crée un token pour l'utilisateur authentifié par JAAS (son UserPrincipal est dans le Subject). */
    public static String issue(Subject subject) {
        UserPrincipal user = subject.getPrincipals(UserPrincipal.class).stream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Subject sans UserPrincipal"));
        return issue(user.getUserId(), DUREE_VIE);
    }

    /** Version avec durée choisie (utile pour tester un token expiré). */
    static String issue(Long userId, Duration duree) {
        byte[] octets = new byte[32];
        ALEA.nextBytes(octets);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(octets);
        TOKENS.put(token, new Entree(userId, Instant.now().plus(duree)));
        return token;
    }

    /** Renvoie l'id de l'utilisateur si le token existe et n'est pas expiré ; sinon vide. */
    public static Optional<Long> valider(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        Entree entree = TOKENS.get(token);
        if (entree == null) {
            return Optional.empty();
        }
        if (entree.estExpire()) {
            TOKENS.remove(token);                // ménage
            return Optional.empty();
        }
        return Optional.of(entree.userId());
    }

    /** Révocation (déconnexion, token compromis) : le token cesse immédiatement d'être valide. */
    public static void revoquer(String token) {
        if (token != null) {
            TOKENS.remove(token);
        }
    }
}