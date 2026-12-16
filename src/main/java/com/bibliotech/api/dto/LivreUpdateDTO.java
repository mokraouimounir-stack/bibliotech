package com.bibliotech.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** JSON reçu pour MODIFIER intégralement un livre (PUT /api/livres/{id}). */
public record LivreUpdateDTO(
        @NotBlank @Size(max = 255) String titre,
        @NotBlank @Size(max = 255) String auteur,
        @Min(1500) @Max(2100)      int    anneePublication,
        @Min(0)                    int    exemplairesTotal,
        @Min(0)                    int    exemplairesDisponibles) {
}