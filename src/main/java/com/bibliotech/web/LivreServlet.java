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
 * Contrôleur du catalogue. Il ne connaît que LivreService :
 * aucune transaction, aucun import jakarta.persistence ici.
 */
@WebServlet("/livres/*")
public class LivreServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final String[] CHAMPS =
            {"titre", "auteur", "anneePublication", "exemplairesTotal", "exemplairesDisponibles"};

    private final transient LivreService livreService = new LivreService();

    // ===================== GET =====================

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        String path = req.getPathInfo();

        if (path == null || path.equals("/")) {                       // GET /livres (+ ?q=)
            String q = req.getParameter("q");
            req.setAttribute("livres", (q == null || q.isBlank())
                    ? livreService.lister()
                    : livreService.rechercher(q.trim()));
            req.getRequestDispatcher("/WEB-INF/livres/list.jsp").forward(req, resp);

        } else if (path.equals("/nouveau")) {                         // GET /livres/nouveau
            afficherFormulaire(req, resp, null, new LinkedHashMap<>(), new LinkedHashMap<>());

        } else if (path.matches("/\\d+")) {                           // GET /livres/{id}
            Optional<Livre> livre = livreService.chercher(lireId(path));
            if (livre.isEmpty()) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            req.setAttribute("livre", livre.get());
            req.getRequestDispatcher("/WEB-INF/livres/detail.jsp").forward(req, resp);

        } else if (path.matches("/\\d+/edit")) {                      // GET /livres/{id}/edit
            long id = lireId(path);
            Optional<Livre> livre = livreService.chercher(id);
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
        req.setCharacterEncoding("UTF-8");
        String path = req.getPathInfo();

        if (path == null || path.equals("/")) {                       // POST /livres
            enregistrer(req, resp, null);

        } else if (path.matches("/\\d+")) {                           // POST /livres/{id}
            enregistrer(req, resp, lireId(path));

        } else if (path.matches("/\\d+/delete")) {                    // POST /livres/{id}/delete
            try {
                livreService.supprimer(lireId(path));
                message(req, "Livre supprimé.");
            } catch (RuntimeException e) {
                message(req, "Impossible de supprimer ce livre.");
            }
            resp.sendRedirect(req.getContextPath() + "/livres");      // PRG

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
        int dispo = (id == null) ? total : lireEntier(form, "exemplairesDisponibles", errors);

        if (errors.isEmpty()) {
            try {
                if (id == null) {
                    Livre livre = livreService.creer(
                            new Livre(form.get("titre"), form.get("auteur"), annee, total));
                    message(req, "Livre « " + livre.getTitre() + " » ajouté.");
                } else {
                    Livre livre = livreService.modifier(id, form.get("titre"), form.get("auteur"),
                                                        annee, total, dispo);
                    message(req, "Livre « " + livre.getTitre() + " » modifié.");
                }
                resp.sendRedirect(req.getContextPath() + "/livres");  // PRG : 302
                return;
            } catch (ValidationException e) {
                errors.putAll(e.getErreurs());                        // une erreur par champ
            } catch (IllegalArgumentException e) {
                errors.put("global", e.getMessage());
            }
        }
        // Rien n'est enregistré : on réaffiche le formulaire avec la saisie et les erreurs
        afficherFormulaire(req, resp, id, form, errors);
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
        form.put("titre", l.getTitre());
        form.put("auteur", l.getAuteur());
        form.put("anneePublication", String.valueOf(l.getAnneePublication()));
        form.put("exemplairesTotal", String.valueOf(l.getExemplairesTotal()));
        form.put("exemplairesDisponibles", String.valueOf(l.getExemplairesDisponibles()));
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

    private static void message(HttpServletRequest req, String texte) {
        req.getSession().setAttribute("message", texte);
    }
}