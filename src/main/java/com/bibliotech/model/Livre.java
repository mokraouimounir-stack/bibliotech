package com.bibliotech.model;

import java.time.Year;

/**
 * Un livre du catalogue.
 * Record = classe immuable : les champs sont "private final" et il n'y a pas de setter.
 */
public record Livre(long id,
                    String titre,
                    String auteur,
                    int anneePublication,
                    int exemplairesTotal,
                    int exemplairesDisponibles) {

    /** Constructeur compact : appelé à chaque "new Livre(...)", il vérifie les données. */
    public Livre {
        if (titre == null || titre.isBlank()) {
            throw new IllegalArgumentException("Le titre est obligatoire.");
        }
        if (auteur == null || auteur.isBlank()) {
            throw new IllegalArgumentException("L'auteur est obligatoire.");
        }
        int anneeCourante = Year.now().getValue();
        if (anneePublication < 1500 || anneePublication > anneeCourante) {
            throw new IllegalArgumentException(
                "L'année doit être comprise entre 1500 et " + anneeCourante + ".");
        }
        if (exemplairesTotal < 0 || exemplairesDisponibles < 0) {
            throw new IllegalArgumentException("Le nombre d'exemplaires ne peut pas être négatif.");
        }
        if (exemplairesDisponibles > exemplairesTotal) {
            throw new IllegalArgumentException(
                "Les exemplaires disponibles ne peuvent pas dépasser le total.");
        }
    }
}