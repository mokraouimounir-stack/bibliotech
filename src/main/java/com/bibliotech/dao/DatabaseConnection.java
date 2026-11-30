package com.bibliotech.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DatabaseConnection {

    private DatabaseConnection() {
        // classe utilitaire : on ne crée pas d'objet DatabaseConnection
    }

    /** Ouvre une NOUVELLE connexion vers PostgreSQL (à fermer avec un try-with-resources). */
    public static Connection get() throws SQLException {
        try {
            Class.forName("org.postgresql.Driver"); // nécessaire dans Tomcat
        } catch (ClassNotFoundException e) {
            throw new SQLException("Driver PostgreSQL introuvable", e);
        }
        String url = lire("DB_URL");
        String user = lire("DB_USER");
        String password = lire("DB_PASSWORD");
        return DriverManager.getConnection(url, user, password);
    }

    /** Lit une variable d'environnement : le mot de passe n'est jamais écrit dans le code. */
    private static String lire(String nom) {
        String valeur = System.getenv(nom);
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalStateException("Variable d'environnement manquante : " + nom);
        }
        return valeur;
    }
}