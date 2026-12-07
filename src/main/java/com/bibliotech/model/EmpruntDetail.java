package com.bibliotech.model;

/** Un emprunt prêt à afficher : avec le titre du livre et le nom de l'étudiant. */
public record EmpruntDetail(Emprunt emprunt, String titreLivre, String nomEtudiant) {

    public boolean enRetard() {
        return emprunt.statut() instanceof StatutEmprunt.EnRetard;
    }

    public double penalite() {
        return PenaliteCalculator.calculerPenalite(emprunt.statut());
    }

    public String statutTexte() {
        return switch (emprunt.statut()) {
            case StatutEmprunt.EnCours e  -> "En cours";
            case StatutEmprunt.EnRetard r -> "En retard (" + r.joursDeRetard() + " j)";
            case StatutEmprunt.Rendu r    -> "Rendu";
        };
    }
}
