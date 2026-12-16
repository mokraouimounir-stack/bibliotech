package com.bibliotech.api.dto;

import com.bibliotech.model.Livre;

/** JSON RENVOYÉ pour un livre (jamais l'entité JPA elle-même). */
public record LivreReadDTO(
        Long id, String titre, String auteur, int anneePublication,
        int exemplairesTotal, int exemplairesDisponibles) {

    public static LivreReadDTO from(Livre l) {
        return new LivreReadDTO(
                l.getId(), l.getTitre(), l.getAuteur(),
                l.getAnneePublication(),
                l.getExemplairesTotal(),
                l.getExemplairesDisponibles());
    }
}