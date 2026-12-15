package com.bibliotech.web;

import com.bibliotech.service.EmpruntService;
import com.bibliotech.service.LivreIndisponibleException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * GET  /emprunts               emprunts non rendus
 * POST /emprunts               emprunter un livre
 * POST /emprunts/{id}/retour   enregistrer un retour
 * Aucune transaction ici : tout est délégué à EmpruntService.
 */
@WebServlet("/emprunts/*")
public class EmpruntServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private final transient EmpruntService empruntService = new EmpruntService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = req.getPathInfo();
        if (path == null || path.equals("/")) {
            req.setAttribute("emprunts", empruntService.listerNonRendus());
            req.getRequestDispatcher("/WEB-INF/emprunts/list.jsp").forward(req, resp);
        } else {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = req.getPathInfo();

        if (path == null || path.equals("/")) {                       // POST /emprunts
            String livreId = req.getParameter("livreId");
            try {
                Long id = empruntService.enregistrerEmprunt(
                        Long.parseLong(livreId),
                        Long.parseLong(req.getParameter("etudiantId")),
                        Integer.parseInt(req.getParameter("duree")));
                message(req, "Emprunt n°" + id + " enregistré.");
                resp.sendRedirect(req.getContextPath() + "/emprunts");
            } catch (LivreIndisponibleException e) {
                message(req, "Aucun exemplaire disponible pour ce livre.");
                resp.sendRedirect(req.getContextPath() + "/livres/" + livreId);
            } catch (IllegalArgumentException e) {                    // id inconnu, nombre invalide...
                message(req, "Emprunt impossible : " + e.getMessage());
                resp.sendRedirect(req.getContextPath() + "/livres");
            }

        } else if (path.matches("/\\d+/retour")) {                    // POST /emprunts/{id}/retour
            try {
                empruntService.enregistrerRetour(Long.parseLong(path.split("/")[1]));
                message(req, "Retour enregistré.");
            } catch (IllegalArgumentException | IllegalStateException e) {
                message(req, e.getMessage());
            }
            resp.sendRedirect(req.getContextPath() + "/emprunts");    // PRG

        } else {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private static void message(HttpServletRequest req, String texte) {
        req.getSession().setAttribute("message", texte);
    }
}