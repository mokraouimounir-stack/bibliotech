package com.bibliotech.dao;

import com.bibliotech.model.Emprunt;
import com.bibliotech.model.PenaliteCalculator;

public class TestConnexion {

    public static void main(String[] args) {
        LivreDAO livreDAO = new LivreDAO();
        EmpruntDAO empruntDAO = new EmpruntDAO();

        System.out.println("Stock d'Effective Java AVANT : "
                + livreDAO.findById(1L).orElseThrow().exemplairesDisponibles());

        // 1er emprunt : doit réussir (il reste 1 exemplaire)
        empruntDAO.enregistrerEmprunt(1L, 1L, 14);
        System.out.println("1er emprunt : OK");
        System.out.println("Stock APRÈS : "
                + livreDAO.findById(1L).orElseThrow().exemplairesDisponibles());

        // 2e emprunt : doit échouer (plus d'exemplaire)
        try {
            empruntDAO.enregistrerEmprunt(1L, 2L, 14);
            System.out.println("2e emprunt : OK ?! (ne devrait pas arriver)");
        } catch (LivreIndisponibleException e) {
            System.out.println("2e emprunt refusé : " + e.getMessage());
        }

        // Emprunts en retard
        System.out.println("\n=== Emprunts en retard (findEnRetard) ===");
        for (Emprunt e : empruntDAO.findEnRetard()) {
            System.out.println("Emprunt n°" + e.id() + " | livre " + e.livreId()
                    + " | statut " + e.statut()
                    + " | pénalité " + PenaliteCalculator.calculerPenalite(e.statut()) + " €");
        }

        // On rend le livre pour remettre la base comme avant
        for (Emprunt e : empruntDAO.findAll()) {
            if (e.livreId() == 1L && e.dateRetourEffective() == null) {
                empruntDAO.enregistrerRetour(e.id());
                System.out.println("\nRetour de l'emprunt n°" + e.id() + " : OK");
            }
        }
        System.out.println("Stock FINAL : "
                + livreDAO.findById(1L).orElseThrow().exemplairesDisponibles());
    }
}