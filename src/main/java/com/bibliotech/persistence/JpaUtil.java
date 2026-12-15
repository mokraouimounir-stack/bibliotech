package com.bibliotech.persistence;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import java.util.HashMap;
import java.util.Map;

/**
 * Point d'accès unique à JPA.
 * - EntityManagerFactory : UN SEUL pour toute l'application (coûteux à créer, thread-safe).
 * - EntityManager       : un NOUVEAU par opération (léger, pas thread-safe).
 */
public final class JpaUtil {

    private static final EntityManagerFactory EMF = creerFactory();

    private JpaUtil() {
    }

    public static EntityManager newEntityManager() {
        return EMF.createEntityManager();
    }

    public static void close() {
        EMF.close();
    }

    /** Crée la factory en injectant les identifiants lus dans les variables d'environnement. */
    private static EntityManagerFactory creerFactory() {
        Map<String, Object> props = new HashMap<>();
        props.put("jakarta.persistence.jdbc.url", lire("DB_URL"));
        props.put("jakarta.persistence.jdbc.user", lire("DB_USER"));
        props.put("jakarta.persistence.jdbc.password", lire("DB_PASSWORD"));
        return Persistence.createEntityManagerFactory("bibliotechPU", props);
    }

    private static String lire(String nom) {
        String valeur = System.getenv(nom);
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalStateException("Variable d'environnement manquante : " + nom);
        }
        return valeur;
    }
}