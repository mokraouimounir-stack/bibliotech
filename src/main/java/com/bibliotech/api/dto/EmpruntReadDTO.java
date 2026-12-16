package com.bibliotech.api.dto;

import com.bibliotech.model.Emprunt;

import java.time.LocalDate;

/** JSON RENVOYÉ pour un emprunt : seulement des valeurs simples, pas d'entités imbriquées. */
public record EmpruntReadDTO(
        Long id, Long livreId, String livreTitre,
        Long etudiantId, String etudiantNumero,
        LocalDate dateEmprunt, LocalDate dateRetourPrevue,
        LocalDate dateRetourEffective, String statut) {

    /** ⚠ L'emprunt doit avoir été chargé avec JOIN FETCH livre + etudiant (sinon LazyInitializationException). */
    public static EmpruntReadDTO from(Emprunt e) {
        return new EmpruntReadDTO(
                e.getId(),
                e.getLivre().getId(),    e.getLivre().getTitre(),
                e.getEtudiant().getId(), e.getEtudiant().getNumeroEtudiant(),
                e.getDateEmprunt(), e.getDateRetourPrevue(),
                e.getDateRetourEffective(), e.getStatut().name());
    }
}