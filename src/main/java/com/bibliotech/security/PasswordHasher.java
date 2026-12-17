package com.bibliotech.security;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Hachage des mots de passe avec BCrypt.
 * - On ne stocke JAMAIS un mot de passe en clair, seulement son hash.
 * - BCrypt ajoute un "sel" aléatoire (2 hash du même mot de passe sont différents)
 *   et est volontairement LENT (coût 10 = 2^10 tours) pour freiner les attaques par force brute.
 */
public final class PasswordHasher {

    private static final int COUT = 10;

    private PasswordHasher() {
    }

    /** Calcule le hash à stocker en base (ex. : "$2a$10$..."). */
    public static String hash(String motDePasse) {
        return BCrypt.hashpw(motDePasse, BCrypt.gensalt(COUT));
    }

    /** Vérifie qu'un mot de passe saisi correspond au hash stocké. */
    public static boolean verify(String motDePasse, String hashStocke) {
        if (motDePasse == null || hashStocke == null) {
            return false;
        }
        try {
            return BCrypt.checkpw(motDePasse, hashStocke);
        } catch (IllegalArgumentException e) {      // hash mal formé en base
            return false;
        }
    }
}