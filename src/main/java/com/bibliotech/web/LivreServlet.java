package com.bibliotech.web;

import com.bibliotech.dao.DAOException;
import com.bibliotech.dao.LivreDAO;
import com.bibliotech.model.Livre;
import com.bibliotech.model.ValidationException;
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
 * GET  /livres               liste (+ recherche ?q=)
 * GET  /livres/{id}          détail
 * GET  /livres/nouveau       formulaire de création
 * POST /livres               création
 * GET  /livres/{id}/edit     formulaire de modification
 * POST /livres/{id}          modification
 * POST /livres/{id}/delete   suppression
 */
@WebServlet("/livres/*")
public class LivreServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final String[] CHAMPS =
            {"titre", "auteur", "anneePublication", "exemplairesTotal", "exemplairesDisponibles"};

    private final transient LivreDAO livreDAO = new LivreDAO();

    // ===================== GET =====================

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        String path = req.getPathInfo();

        if (path == null || path.equals("/")) {                       // GET /livres (+ ?q=)
            String q = req.getParameter("q");
            if (q == null || q.isBlank()) {
                req.setAttribute("livres", livreDAO.findAll());
            } else {
                req.setAttribute("livres", livreDAO.findByTitre(q.trim()));   // Bonus 2 : recherche
            }
            req.getRequestDispatcher("/WEB-INF/livres/list.jsp").forward(req, resp);

        } else if (path.equals("/nouveau")) {                         // GET /livres/nouveau
            afficherFormulaire(req, resp, null, new LinkedHashMap<>(), new LinkedHashMap<>());

        } else if (path.matches("/\\d+")) {                           // GET /livres/{id}
            Optional<Livre> livre = livreDAO.findById(lireId(path));
            if (livre.isEmpty()) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            req.setAttribute("livre", livre.get());
            req.getRequestDispatcher("/WEB-INF/livres/detail.jsp").forward(req, resp);

        } else if (path.matches("/\\d+/edit")) {                      // GET /livres/{id}/edit
            long id = lireId(path);
            Optional<Livre> livre = livreDAO.findById(id);
            if (livre.isEmpty()) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            afficherFormulaire(req, resp, id, versFormulaire(livre.get()), new LinkedHashMap<>());

        } else {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    // ===================== POST =====================

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");   // pour garder les accents des titres
        String path = req.getPathInfo();

        if (path == null || path.equals("/")) {                       // POST /livres
            enregistrer(req, resp, null);

        } else if (path.matches("/\\d+")) {                           // POST /livres/{id}
            enregistrer(req, resp, lireId(path));

        } else if (path.matches("/\\d+/delete")) {                    // POST /livres/{id}/delete
            try {
                livreDAO.delete(lireId(path));
                message(req, "Livre supprimé.");
            } catch (DAOException e) {
                message(req, "Impossible de supprimer ce livre : il a un historique d'emprunts.");
            }
            resp.sendRedirect(req.getContextPath() + "/livres");      // PRG : 302 vers la liste

        } else {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    /** Création (id == null) ou modification (id != null). */
    private void enregistrer(HttpServletRequest req, HttpServletResponse resp, Long id)
            throws ServletException, IOException {
        Map<String, String> form = new LinkedHashMap<>();
        for (String champ : CHAMPS) {
            String valeur = req.getParameter(champ);
            form.put(champ, valeur == null ? "" : valeur.trim());
        }

        Map<String, String> errors = new LinkedHashMap<>();
        int annee = lireEntier(form, "anneePublication", errors);
        int total = lireEntier(form, "exemplairesTotal", errors);
        int dispo = lireEntier(form, "exemplairesDisponibles", errors);

        Livre livre = null;
        if (errors.isEmpty()) {
            try {
                livre = new Livre(id == null ? 0 : id, form.get("titre"), form.get("auteur"),
                                  annee, total, dispo);
            } catch (IllegalArgumentException e) {          // levée par le Record (B.4)
                if (e instanceof ValidationException ve) {
                    errors.putAll(ve.getErreurs());
                } else {
                    errors.put("global", e.getMessage());
                }
            }
        }

        if (!errors.isEmpty()) {
            afficherFormulaire(req, resp, id, form, errors);
            return;
        }

        if (id == null) {
            livreDAO.save(livre);
            message(req, "Livre « " + livre.titre() + " » ajouté.");
        } else {
            livreDAO.update(id, livre);
            message(req, "Livre « " + livre.titre() + " » modifié.");
        }
        resp.sendRedirect(req.getContextPath() + "/livres");          // PRG : 302 vers la liste
    }

    // ===================== utilitaires =====================

    private void afficherFormulaire(HttpServletRequest req, HttpServletResponse resp, Long livreId,
                                    Map<String, String> form, Map<String, String> errors)
            throws ServletException, IOException {
        req.setAttribute("livreId", livreId);
        req.setAttribute("form", form);
        req.setAttribute("errors", errors);
        req.getRequestDispatcher("/WEB-INF/livres/form.jsp").forward(req, resp);
    }

    private static Map<String, String> versFormulaire(Livre l) {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("titre", l.titre());
        form.put("auteur", l.auteur());
        form.put("anneePublication", String.valueOf(l.anneePublication()));
        form.put("exemplairesTotal", String.valueOf(l.exemplairesTotal()));
        form.put("exemplairesDisponibles", String.valueOf(l.exemplairesDisponibles()));
        return form;
    }

    private static int lireEntier(Map<String, String> form, String champ, Map<String, String> errors) {
        try {
            return Integer.parseInt(form.get(champ));
        } catch (NumberFormatException e) {
            errors.put(champ, "Veuillez saisir un nombre entier.");
            return 0;
        }
    }

    private static long lireId(String path) {
        return Long.parseLong(path.split("/")[1]);
    }

    /** Message affiché une seule fois sur la page suivante (après le redirect). */
    private static void message(HttpServletRequest req, String texte) {
        req.getSession().setAttribute("message", texte);
    }
}