package com.bibliotech.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Bonus 1 : Alice et Bob empruntent le dernier exemplaire d'Effective Java en même temps. */
class RaceConditionTest {

    private static final long LIVRE_ID = 1L;   // Effective Java : 1 seul exemplaire

    @BeforeEach
    void avant() throws Exception {
        remettreLaBaseEnEtat();
    }

    @AfterEach
    void apres() throws Exception {
        remettreLaBaseEnEtat();
    }

    @Test
    void deuxEtudiantsNePeuventPasEmprunterLeDernierExemplaire() throws Exception {
        // DAO "ralenti" : chaque emprunt attend 500 ms entre la vérification du stock et l'UPDATE
        EmpruntDAO dao = new EmpruntDAO() {
            @Override
            protected void apresVerificationStock() {
                try {
                    Thread.sleep(500);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        };

        CountDownLatch depart = new CountDownLatch(1);
        AtomicInteger reussites = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(2);

        for (long etudiantId = 1; etudiantId <= 2; etudiantId++) {   // 1 = Alice, 2 = Bob
            long id = etudiantId;
            pool.submit(() -> {
                depart.await();                 // les 2 threads attendent le "top départ"
                try {
                    dao.enregistrerEmprunt(LIVRE_ID, id, 14);
                    reussites.incrementAndGet();
                } catch (LivreIndisponibleException e) {
                    // refus normal : plus d'exemplaire
                }
                return null;
            });
        }

        depart.countDown();                     // top départ : Alice et Bob cliquent en même temps
        pool.shutdown();
        pool.awaitTermination(10, TimeUnit.SECONDS);

        int stock = lireStock();
        System.out.println("Emprunts réussis : " + reussites.get() + " | stock final : " + stock);

        assertEquals(1, reussites.get(), "Un seul emprunt aurait dû réussir");
        assertEquals(0, stock, "Le stock ne doit jamais passer sous 0");
    }

    // ---------- utilitaires ----------

    private static int lireStock() throws Exception {
        try (Connection c = DatabaseConnection.get();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT exemplaires_disponibles FROM livre WHERE id = ?")) {
            ps.setLong(1, LIVRE_ID);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Remet Effective Java à 1 exemplaire disponible et supprime les emprunts créés par le test. */
    private static void remettreLaBaseEnEtat() throws Exception {
        try (Connection c = DatabaseConnection.get()) {
            try (PreparedStatement ps = c.prepareStatement(
                    "DELETE FROM emprunt WHERE livre_id = ? AND date_retour_effective IS NULL")) {
                ps.setLong(1, LIVRE_ID);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE livre SET exemplaires_disponibles = 1 WHERE id = ?")) {
                ps.setLong(1, LIVRE_ID);
                ps.executeUpdate();
            }
        }
    }
}