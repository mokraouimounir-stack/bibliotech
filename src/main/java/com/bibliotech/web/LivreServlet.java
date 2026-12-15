package com.bibliotech.web;

import com.bibliotech.model.Livre;
import com.bibliotech.model.ValidationException;
import com.bibliotech.service.LivreService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Contrôleur du catalogue. Il ne parle QU'AU LivreService (jamais à JPA directement).
 *
 * GET  /livres              -> liste (+ recherche ?q=..., + ?naif=true pour l'exercice 7.2)
 * GET  /livres/nouveau      -> formulaire de création
 * GET  /livres/{id}         -> détail
 * GET  /livres/{id}/edit    -> formulaire de modification
 * POST /livres              -> création
 * POST /livres/{id}         -> modification
 * POST /livres/{id}/delete  -> suppression
 */
@WebServlet("/livres/*")
public class LivreServlet extends HttpServlet {

    private static final String JSP = "/WEB-INF/livres/";

    private final LivreService livreService = new LivreService();

    // ======================= GET =======================

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String path = req.getPathInfo();   // null, "/", "/nouveau", "/3", "/3/edit"

        // ---- Liste / recherche ----
        if (path == null || path.equals("/")) {
            String q = req.getParameter("q");
            req.setAttribute("livres", (q == null || q.isBlank())
                    ? livreService.lister()
                    : livreService.rechercher(q.trim()));

            boolean naif = "true".equals(req.getParameter("naif"));      // exercice 7.2
            req.setAttribute("enCours", livreService.empruntsEnCoursParLivre(naif));

            req.getRequestDispatcher(JSP + "list.jsp").forward(req, resp);
            return;
        }

        // ---- Formulaire de création ----
        if (path.equals("/nouveau")) {
            req.getRequestDispatcher(JSP + "form.jsp").forward(req, resp);
            return;
        }

        String[] morceaux = path.substring(1).split("/");   // "3/edit" -> ["3", "edit"]
        Long id = parseId(morceaux[0]);
        if (id == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        Optional<Livre> livre = livreService.chercher(id);
        if (livre.isEmpty()) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Livre introuvable");
            return;
        }

        // ---- Détail ----
        if (morceaux.length == 1) {
            req.setAttribute("livre", livre.get());
            req.getRequestDispatcher(JSP + "detail.jsp").forward(req, resp);
            return;
        }

        // ---- Formulaire de modification (pré-rempli) ----
        if (morceaux.length == 2 && morceaux[1].equals("edit")) {
            Livre l = livre.get();
            req.setAttribute("livreId", l.getId());
            req.setAttribute("titre", l.getTitre());
            req.setAttribute("auteur", l.getAuteur());
            req.setAttribute("anneePublication", l.getAnneePublication());
            req.setAttribute("exemplairesTotal", l.getExemplairesTotal());
            req.setAttribute("exemplairesDisponibles", l.getExemplairesDisponibles());
            req.getRequestDispatcher(JSP + "form.jsp").forward(req, resp);
            return;
        }

        resp.sendError(HttpServletResponse.SC_NOT_FOUND);
    }

    // ======================= POST =======================

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        req.setCharacterEncoding("UTF-8");
        String path = req.getPathInfo();

        // ---- Création ----
        if (path == null || path.equals("/")) {
            enregistrer(req, resp, null);
            return;
        }

        String[] morceaux = path.substring(1).split("/");
        Long id = parseId(morceaux[0]);
        if (id == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        // ---- Suppression ----
        if (morceaux.length == 2 && morceaux[1].equals("delete")) {
            livreService.supprimer(id);
            req.getSession().setAttribute("message", "Livre supprimé.");
            resp.sendRedirect(req.getContextPath() + "/livres");          // PRG
            return;
        }

        // ---- Modification ----
        if (morceaux.length == 1) {
            enregistrer(req, resp, id);
            return;
        }

        resp.sendError(HttpServletResponse.SC_NOT_FOUND);
    }

    /** Création (id == null) ou modification (id != null), avec gestion des erreurs du formulaire. */
    private void enregistrer(HttpServletRequest req, HttpServletResponse resp, Long id)
            throws ServletException, IOException {

        String titre = req.getParameter("titre");
        String auteur = req.getParameter("auteur");
        Map<String, String> erreurs = new LinkedHashMap<>();

        Integer annee = parseEntier(req.getParameter("anneePublication"), "anneePublication", erreurs);
        Integer total = parseEntier(req.getParameter("exemplairesTotal"), "exemplairesTotal", erreurs);
        Integer dispo = (id == null)
                ? total                                   // création : on ignore le champ "disponibles"
                : parseEntier(req.getParameter("exemplairesDisponibles"), "exemplairesDisponibles", erreurs);

        try {
            if (!erreurs.isEmpty()) {
                throw new ValidationException(erreurs);
            }
            if (id == null) {
                Livre livre = livreService.creer(new Livre(titre, auteur, annee, total));
                req.getSession().setAttribute("message", "Livre « " + livre.getTitre() + " » ajouté.");
            } else {
                livreService.modifier(id, titre, auteur, annee, total, dispo);
                req.getSession().setAttribute("message", "Livre modifié.");
            }
            resp.sendRedirect(req.getContextPath() + "/livres");          // PRG
        } catch (ValidationException e) {
            // On renvoie le formulaire avec les valeurs saisies et les messages d'erreur
            req.setAttribute("erreurs", e.getErreurs());
            req.setAttribute("livreId", id);
            req.setAttribute("titre", titre);
            req.setAttribute("auteur", auteur);
            req.setAttribute("anneePublication", req.getParameter("anneePublication"));
            req.setAttribute("exemplairesTotal", req.getParameter("exemplairesTotal"));
            req.setAttribute("exemplairesDisponibles", req.getParameter("exemplairesDisponibles"));
            req.getRequestDispatcher(JSP + "form.jsp").forward(req, resp);
        }
    }

    // ======================= utilitaires =======================

    private static Long parseId(String texte) {
        try {
            return Long.valueOf(texte);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Integer parseEntier(String texte, String champ, Map<String, String> erreurs) {
        try {
            return Integer.valueOf(texte.trim());
        } catch (NumberFormatException | NullPointerException e) {
            erreurs.put(champ, "Veuillez saisir un nombre entier.");
            return 0;
        }
    }
}