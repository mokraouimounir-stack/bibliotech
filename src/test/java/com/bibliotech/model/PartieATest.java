package com.bibliotech.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class PartieATest {

    // ---------- A.1 : validation des Records ----------

    @Test
    void livreValide() {
        Livre l = new Livre(1, "Effective Java", "Joshua Bloch", 2018, 3, 2);
        assertEquals("Effective Java", l.titre());
    }

    @Test
    void livreTitreVideRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> new Livre(1, "  ", "Hugo", 1862, 1, 1));
    }

    @Test
    void livreAnneeTropAncienneRefusee() {
        assertThrows(IllegalArgumentException.class,
                () -> new Livre(1, "Titre", "Auteur", 1200, 1, 1));
    }

    @Test
    void livreDisponiblesSuperieursAuTotalRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> new Livre(1, "Titre", "Auteur", 2000, 2, 5));
    }

    @Test
    void etudiantNumeroInvalideRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> new Etudiant(1, "et12", "Martin", "Alice", "alice@univ.fr"));
    }

    @Test
    void etudiantEmailSansArobaseRefuse() {
        assertThrows(IllegalArgumentException.class,
                () -> new Etudiant(1, "ET123456", "Martin", "Alice", "alice.univ.fr"));
    }

    // ---------- A.3 : calcul de la pénalité ----------

    @Test
    void enCoursPenaliteZero() {
        assertEquals(0.0, PenaliteCalculator.calculerPenalite(
                new StatutEmprunt.EnCours(LocalDate.now())));
    }

    @Test
    void renduATempsPenaliteZero() {
        assertEquals(0.0, PenaliteCalculator.calculerPenalite(
                new StatutEmprunt.Rendu(LocalDate.now(), false, 0)));
    }

    @Test
    void renduAvec4JoursDeRetard() {
        assertEquals(2.0, PenaliteCalculator.calculerPenalite(
                new StatutEmprunt.Rendu(LocalDate.now(), true, 4)));   // 4 × 0,50 €
    }

    @Test
    void enRetardDe10Jours() {
        assertEquals(5.0, PenaliteCalculator.calculerPenalite(
                new StatutEmprunt.EnRetard(LocalDate.now(), 10)));     // 10 × 0,50 €
    }

    @Test
    void enRetardPlafonneA30Euros() {
        assertEquals(30.0, PenaliteCalculator.calculerPenalite(
                new StatutEmprunt.EnRetard(LocalDate.now(), 100)));    // 50 € → plafonné à 30 €
    }
}