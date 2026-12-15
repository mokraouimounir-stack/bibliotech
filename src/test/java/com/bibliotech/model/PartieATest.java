package com.bibliotech.model;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.bibliotech.service.LivreService;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

/**
 * Tests du modèle.
 * - La validation ne se fait plus dans un constructeur de record, mais par Bean Validation
 *   (annotations @NotBlank, @Min, @Pattern... sur les entités).
 * - Le calcul de pénalité (sealed interface + switch) est inchangé depuis le TP précédent.
 */
class PartieATest {

    private static final Validator VALIDATOR =
            Validation.buildDefaultValidatorFactory().getValidator();

    // ---------- Validation des entités (Bean Validation) ----------

    @Test
    void livreValide() {
        assertDoesNotThrow(() -> LivreService.valider(new Livre("Effective Java", "Joshua Bloch", 2018, 3)));
    }

    @Test
    void livreTitreVideRefuse() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> LivreService.valider(new Livre("  ", "Hugo", 1862, 1)));
        assertTrue(e.getErreurs().containsKey("titre"));
    }

    @Test
    void livreAnneeTropAncienneRefusee() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> LivreService.valider(new Livre("Titre", "Auteur", 1200, 1)));
        assertTrue(e.getErreurs().containsKey("anneePublication"));
    }

    @Test
    void livreDisponiblesSuperieursAuTotalRefuse() {
        Livre livre = new Livre("Titre", "Auteur", 2000, 2);
        livre.setExemplairesDisponibles(5);
        ValidationException e = assertThrows(ValidationException.class, () -> LivreService.valider(livre));
        assertTrue(e.getErreurs().containsKey("exemplairesDisponibles"));
    }

    @Test
    void etudiantNumeroInvalideRefuse() {
        assertFalse(VALIDATOR.validate(new Etudiant("et12", "Martin", "Alice", "alice@univ.fr")).isEmpty());
    }

    @Test
    void etudiantEmailSansArobaseRefuse() {
        assertFalse(VALIDATOR.validate(new Etudiant("ET123456", "Martin", "Alice", "alice.univ.fr")).isEmpty());
    }

    @Test
    void etudiantValide() {
        assertTrue(VALIDATOR.validate(new Etudiant("ET123456", "Martin", "Alice", "alice@univ.fr")).isEmpty());
    }

    // ---------- Calcul de la pénalité (inchangé) ----------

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
                new StatutEmprunt.Rendu(LocalDate.now(), true, 4)));
    }

    @Test
    void enRetardDe10Jours() {
        assertEquals(5.0, PenaliteCalculator.calculerPenalite(
                new StatutEmprunt.EnRetard(LocalDate.now(), 10)));
    }

    @Test
    void enRetardPlafonneA30Euros() {
        assertEquals(30.0, PenaliteCalculator.calculerPenalite(
                new StatutEmprunt.EnRetard(LocalDate.now(), 100)));
    }

    // ---------- Statut calculé par l'entité Emprunt ----------

    @Test
    void empruntDontLaDateEstDepasseeEstEnRetard() {
        Livre livre = new Livre("Titre", "Auteur", 2000, 1);
        Etudiant etudiant = new Etudiant("ET123456", "Martin", "Alice", "alice@univ.fr");
        Emprunt emprunt = new Emprunt(livre, etudiant,
                LocalDate.now().minusDays(20), LocalDate.now().minusDays(6));
        assertTrue(emprunt.isEnRetard());
        assertEquals(3.0, emprunt.getPenalite());                 // 6 jours × 0,50 €
    }
}