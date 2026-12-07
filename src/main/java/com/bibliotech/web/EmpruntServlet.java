package com.bibliotech.web;

import com.bibliotech.dao.EmpruntDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * GET  /emprunts               liste des emprunts en cours
 * POST /emprunts/{id}/retour   enregistre le retour d'un emprunt
 */
@WebServlet("/emprunts/*")
public class EmpruntServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private final transient EmpruntDAO empruntDAO = new EmpruntDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = req.getPathInfo();
        if (path == null || path.equals("/")) {
            req.setAttribute("emprunts", empruntDAO.findEnCoursAvecDetails());
            req.getRequestDispatcher("/WEB-INF/emprunts/list.jsp").forward(req, resp);
        } else {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = req.getPathInfo();
        if (path != null && path.matches("/\\d+/retour")) {
            long id = Long.parseLong(path.split("/")[1]);
            try {
                empruntDAO.enregistrerRetour(id);
                req.getSession().setAttribute("message", "Retour enregistré.");
            } catch (IllegalArgumentException | IllegalStateException e) {
                req.getSession().setAttribute("message", e.getMessage());
            }
            resp.sendRedirect(req.getContextPath() + "/emprunts");   // PRG : 302 vers la liste
        } else {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }
}
