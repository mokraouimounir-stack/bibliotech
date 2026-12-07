package com.bibliotech.model;

import java.util.regex.Pattern;

/** Un étudiant inscrit à la bibliothèque. */
public record Etudiant(long id,
                       String numeroEtudiant,
                       String nom,
                       String prenom,
                       String email) {

    /** Format du numéro : 2 lettres majuscules + 6 chiffres (ex. ET123456). */
    private static final Pattern FORMAT_NUMERO = Pattern.compile("[A-Z]{2}\\d{6}");

    public Etudiant {
        if (numeroEtudiant == null || numeroEtudiant.isBlank()) {
            throw new IllegalArgumentException("Le numéro étudiant est obligatoire.");
        }
        if (!FORMAT_NUMERO.matcher(numeroEtudiant).matches()) {
            throw new IllegalArgumentException(
                "Le numéro étudiant doit avoir le format AA999999 (ex. ET123456).");
        }
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom est obligatoire.");
        }
        if (prenom == null || prenom.isBlank()) {
            throw new IllegalArgumentException("Le prénom est obligatoire.");
        }
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("L'email est obligatoire.");
        }
        if (!email.contains("@")) {
            throw new IllegalArgumentException("L'email doit contenir un @.");
        }
    }
}