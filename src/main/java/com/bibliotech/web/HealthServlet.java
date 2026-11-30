package com.bibliotech.web;

import com.bibliotech.dao.DatabaseConnection;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

@WebServlet("/health")           // répond à l'adresse /bibliotech/health
public class HealthServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("text/plain");  // texte brut, pas de HTML
        resp.setCharacterEncoding("UTF-8");

        try (Connection c = DatabaseConnection.get();
             PreparedStatement ps = c.prepareStatement("SELECT version()");
             ResultSet rs = ps.executeQuery()) {

            rs.next();
            resp.getWriter().write("OK · " + rs.getString(1));   // code 200 par défaut

        } catch (Exception e) {
            log("Health check KO", e);       // le détail de l'erreur va dans la Console
            resp.setStatus(500);
            resp.getWriter().write("KO");
        }
    }
}