package com.bibliotech.model;

import java.time.LocalDate;

/**
 * Statut d'un emprunt. L'interface est "sealed" (scellée) :
 * seules les 3 variantes listées dans "permits" peuvent l'implémenter.
 */
public sealed interface StatutEmprunt
        permits StatutEmprunt.EnCours,
                StatutEmprunt.Rendu,
                StatutEmprunt.EnRetard {

    /** Pas encore rendu, et la date limite n'est pas dépassée. */
    record EnCours(LocalDate dateLimite) implements StatutEmprunt {}

    /**
     * Rendu. On stocke aussi le nombre de jours de retard
     * (le sujet le permet : "si vous avez stocké le retard"),
     * sinon on ne pourrait pas calculer la pénalité d'un livre rendu en retard.
     */
    record Rendu(LocalDate dateRetour, boolean enRetardLorsDuRetour, long joursDeRetard)
            implements StatutEmprunt {}

    /** Pas encore rendu, et la date limite est dépassée. */
    record EnRetard(LocalDate dateLimite, long joursDeRetard) implements StatutEmprunt {}
}