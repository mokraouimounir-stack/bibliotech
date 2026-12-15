package com.bibliotech.web;

import com.bibliotech.model.Livre;
import com.bibliotech.persistence.JpaUtil;
import jakarta.persistence.EntityManager;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;

/**
 * Exercice 7.1 — Démonstration de la LazyInitializationException.
 * Servlet de DIAGNOSTIC uniquement (elle utilise JPA directement, ce que les vraies Servlets
 * ne font pas). Réponse en texte brut.
 *
 * GET /diagnostic/lazy              -> le bug
 * GET /diagnostic/lazy-join-fetch   -> correction 1 : JOIN FETCH
 * GET /diagnostic/lazy-osiv         -> correction 2 : EntityManager ouvert pendant tout le traitement
 */
@WebServlet("/diagnostic/*")
public class DiagnosticServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final long LIVRE_ID = 1L;   // Effective Java

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("text/plain");
        resp.setCharacterEncoding("UTF-8");
        PrintWriter out = resp.getWriter();
        String path = req.getPathInfo() == null ? "" : req.getPathInfo();

        switch (path) {
            case "/lazy" -> lazyBug(out);
            case "/lazy-join-fetch" -> lazyJoinFetch(out);
            case "/lazy-osiv" -> lazyOsiv(out);
            default -> out.println("Adresses : /diagnostic/lazy, /diagnostic/lazy-join-fetch, /diagnostic/lazy-osiv");
        }
    }

    /** LE BUG : on accède à la collection LAZY après avoir fermé l'EntityManager. */
    private void lazyBug(PrintWriter out) {
        out.println("=== 7.1 : LazyInitializationException ===");
        Livre livre;
        try (EntityManager em = JpaUtil.newEntityManager()) {
            livre = em.find(Livre.class, LIVRE_ID);
        }                                           // <- l'EntityManager est FERMÉ ici
        try {
            int nb = livre.getEmprunts().size();    // <- Hibernate doit aller en base... impossible
            out.println("Nombre d'emprunts : " + nb);
        } catch (RuntimeException e) {
            out.println("ERREUR : " + e.getClass().getName());
            out.println(e.getMessage());
        }
    }

    /** CORRECTION 1 : JOIN FETCH -> les emprunts sont chargés EN MÊME TEMPS que le livre. */
    private void lazyJoinFetch(PrintWriter out) {
        out.println("=== 7.1 : correction 1 (JOIN FETCH) ===");
        Livre livre;
        try (EntityManager em = JpaUtil.newEntityManager()) {
            livre = em.createQuery("""
                    SELECT l FROM Livre l
                    LEFT JOIN FETCH l.emprunts
                    WHERE l.id = :id
                    """, Livre.class)
                      .setParameter("id", LIVRE_ID)
                      .getSingleResult();
        }                                           // EntityManager fermé, mais les emprunts sont déjà là
        out.println("Nombre d'emprunts : " + livre.getEmprunts().size() + "  -> OK");
    }

    /** CORRECTION 2 : Open Session In View -> l'EntityManager reste ouvert pendant tout le traitement. */
    private void lazyOsiv(PrintWriter out) {
        out.println("=== 7.1 : correction 2 (Open Session In View) ===");
        try (EntityManager em = JpaUtil.newEntityManager()) {
            Livre livre = em.find(Livre.class, LIVRE_ID);
            // l'EntityManager est encore ouvert : Hibernate peut charger la collection à la demande
            out.println("Nombre d'emprunts : " + livre.getEmprunts().size() + "  -> OK");
        }
    }
}