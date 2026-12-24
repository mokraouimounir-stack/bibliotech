package com.bibliotech.persistence;

import com.bibliotech.model.Livre;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/** Tests d'intégration du LivreRepository sur la base H2 en mémoire (exercice 7.2). */
class LivreRepositoryIT {

    private final LivreRepository repo = new LivreRepository();

    @BeforeAll
    static void baseDeTest() {
        DonneesDeTest.activerBaseDeTest();     // H2 au lieu de PostgreSQL
    }

    @BeforeEach
    void baseVide() {
        DonneesDeTest.viderTout();             // chaque test part d'une base vide
    }

    @Test
    void list_returns_paginated_result() {
        IntStream.range(0, 25).forEach(i ->
                repo.save(new Livre("Titre-" + i, "Auteur", 2020, 1)));

        var page0 = repo.findAll(0, 10);
        var page1 = repo.findAll(1, 10);
        var page2 = repo.findAll(2, 10);

        assertThat(page0).hasSize(10);
        assertThat(page1).hasSize(10);
        assertThat(page2).hasSize(5);
    }

    @Test
    void les_pages_ne_se_chevauchent_pas() {
        IntStream.range(0, 25).forEach(i ->
                repo.save(new Livre("Titre-" + i, "Auteur", 2020, 1)));

        List<Long> ids0 = repo.findAll(0, 10).stream().map(Livre::getId).toList();
        List<Long> ids1 = repo.findAll(1, 10).stream().map(Livre::getId).toList();

        assertThat(ids0).doesNotContainAnyElementsOf(ids1);   // aucun livre sur deux pages
    }

    @Test
    void page_au_dela_de_la_fin_est_vide() {
        IntStream.range(0, 5).forEach(i ->
                repo.save(new Livre("Titre-" + i, "Auteur", 2020, 1)));

        assertThat(repo.findAll(3, 10)).isEmpty();
    }

    @Test
    void recherche_paginee_par_titre_ou_auteur() {
        repo.save(new Livre("Effective Java", "Joshua Bloch", 2018, 1));
        repo.save(new Livre("Java Concurrency in Practice", "Brian Goetz", 2006, 2));
        repo.save(new Livre("Les Misérables", "Victor Hugo", 1862, 4));

        assertThat(repo.rechercher("java", 0, 10))
                .extracting(Livre::getTitre)
                .containsExactly("Effective Java", "Java Concurrency in Practice");
        assertThat(repo.rechercher("hugo", 0, 10)).hasSize(1);
    }
}