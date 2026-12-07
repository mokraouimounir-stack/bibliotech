package com.bibliotech.model;

import java.time.Year;
import java.util.LinkedHashMap;
import java.util.Map;

public record Livre(long id,
                    String titre,
                    String auteur,
                    int anneePublication,
                    int exemplairesTotal,
                    int exemplairesDisponibles) {

    public Livre {
        Map<String, String> erreurs = new LinkedHashMap<>();
        int anneeCourante = Year.now().getValue();

        if (titre == null || titre.isBlank()) {
            erreurs.put("titre", "Le titre est obligatoire.");
        }
        if (auteur == null || auteur.isBlank()) {
            erreurs.put("auteur", "L'auteur est obligatoire.");
        }
        if (anneePublication < 1500 || anneePublication > anneeCourante) {
            erreurs.put("anneePublication", "L'année doit être entre 1500 et " + anneeCourante + ".");
        }
        if (exemplairesTotal < 0) {
            erreurs.put("exemplairesTotal", "Le nombre d'exemplaires ne peut pas être négatif.");
        }
        if (exemplairesDisponibles < 0) {
            erreurs.put("exemplairesDisponibles", "Le nombre de disponibles ne peut pas être négatif.");
        } else if (exemplairesDisponibles > exemplairesTotal) {
            erreurs.put("exemplairesDisponibles", "Les disponibles ne peuvent pas dépasser le total.");
        }

        if (!erreurs.isEmpty()) {
            throw new ValidationException(erreurs);   // c'est bien une IllegalArgumentException
        }
    }
}