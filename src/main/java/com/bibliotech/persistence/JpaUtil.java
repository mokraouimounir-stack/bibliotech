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
 *
 * Unité de persistance utilisée :
 * - par défaut "bibliotechPU" (PostgreSQL, identifiants lus dans DB_URL / DB_USER / DB_PASSWORD) ;
 * - si la propriété système "bibliotech.persistence.unit" est définie (tests : "bibliotechTestPU"),
 *   c'est cette unité qui est utilisée (H2 en mémoire, aucune variable d'environnement nécessaire).
 */
public final class JpaUtil {

    public static final String PROPRIETE_UNITE = "bibliotech.persistence.unit";
    private static final String UNITE_PAR_DEFAUT = "bibliotechPU";

    private static final EntityManagerFactory EMF = creerFactory();

    private JpaUtil() {
    }

    public static EntityManager newEntityManager() {
        return EMF.createEntityManager();
    }

    public static void close() {
        EMF.close();
    }

    private static EntityManagerFactory creerFactory() {
        String unite = System.getProperty(PROPRIETE_UNITE, UNITE_PAR_DEFAUT);

        if (!UNITE_PAR_DEFAUT.equals(unite)) {
            // Tests : tout est dans le persistence.xml de test (H2 en mémoire)
            return Persistence.createEntityManagerFactory(unite);
        }

        // Production : on injecte les identifiants lus dans les variables d'environnement
        Map<String, Object> props = new HashMap<>();
        props.put("jakarta.persistence.jdbc.url", lire("DB_URL"));
        props.put("jakarta.persistence.jdbc.user", lire("DB_USER"));
        props.put("jakarta.persistence.jdbc.password", lire("DB_PASSWORD"));
        return Persistence.createEntityManagerFactory(UNITE_PAR_DEFAUT, props);
    }

    private static String lire(String nom) {
        String valeur = System.getenv(nom);
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalStateException("Variable d'environnement manquante : " + nom);
        }
        return valeur;
    }
}