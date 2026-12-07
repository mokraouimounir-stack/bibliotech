package com.bibliotech.model;

/** Calcule la pénalité de retard d'un emprunt. */
public final class PenaliteCalculator {

    private static final double TARIF_PAR_JOUR = 0.50;
    private static final double PLAFOND = 30.00;

    /** Classe utilitaire : on ne crée jamais d'objet PenaliteCalculator. */
    private PenaliteCalculator() {
    }

    public static double calculerPenalite(StatutEmprunt statut) {
        return switch (statut) {
            case StatutEmprunt.EnCours enCours -> 0.00;

            case StatutEmprunt.Rendu rendu when rendu.enRetardLorsDuRetour() ->
                    rendu.joursDeRetard() * TARIF_PAR_JOUR;

            case StatutEmprunt.Rendu rendu -> 0.00;   // rendu à temps

            case StatutEmprunt.EnRetard enRetard ->
                    Math.min(enRetard.joursDeRetard() * TARIF_PAR_JOUR, PLAFOND);
        };
    }
}
