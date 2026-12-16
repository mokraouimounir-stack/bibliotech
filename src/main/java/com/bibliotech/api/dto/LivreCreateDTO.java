package com.bibliotech.api.dto;

import com.bibliotech.model.Livre;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** JSON reçu pour CRÉER un livre (POST /api/livres). */
public record LivreCreateDTO(
        @NotBlank @Size(max = 255) String titre,
        @NotBlank @Size(max = 255) String auteur,
        @Min(1500) @Max(2100)      int    anneePublication,
        @Min(0)                    int    exemplairesTotal) {

    /** DTO -> entité, avec le pattern Builder (exercice 2.6). */
    public Livre toEntity() {
        return Livre.builder()
                .titre(titre)
                .auteur(auteur)
                .anneePublication(anneePublication)
                .exemplairesTotal(exemplairesTotal)
                .build();
    }
}