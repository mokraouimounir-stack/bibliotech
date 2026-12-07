package com.bibliotech.dao;

import com.bibliotech.model.Livre;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Accès à la table "livre". Uniquement des PreparedStatement + try-with-resources. */
public class LivreDAO implements GenericDAO<Livre, Long> {

    private static final String SQL_FIND_ALL =
            "SELECT * FROM livre ORDER BY titre";
    private static final String SQL_FIND_BY_ID =
            "SELECT * FROM livre WHERE id = ?";
    private static final String SQL_FIND_BY_TITRE =
            "SELECT * FROM livre WHERE titre ILIKE ? ORDER BY titre";
    private static final String SQL_INSERT =
            "INSERT INTO livre (titre, auteur, annee_publication, exemplaires_total, exemplaires_disponibles) "
          + "VALUES (?, ?, ?, ?, ?)";
    private static final String SQL_UPDATE =
            "UPDATE livre SET titre = ?, auteur = ?, annee_publication = ?, "
          + "exemplaires_total = ?, exemplaires_disponibles = ? WHERE id = ?";
    private static final String SQL_DELETE =
            "DELETE FROM livre WHERE id = ?";

    @Override
    public List<Livre> findAll() {
        try (Connection c = DatabaseConnection.get();
             PreparedStatement ps = c.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = ps.executeQuery()) {
            List<Livre> livres = new ArrayList<>();
            while (rs.next()) {
                livres.add(mapper(rs));
            }
            return livres;
        } catch (SQLException e) {
            throw new DAOException("Impossible de lister les livres", e);
        }
    }

    @Override
    public Optional<Livre> findById(Long id) {
        try (Connection c = DatabaseConnection.get();
             PreparedStatement ps = c.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapper(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DAOException("Impossible de lire le livre " + id, e);
        }
    }

    /** Recherche par titre (pour le bonus 2). ILIKE = insensible aux majuscules. */
    public List<Livre> findByTitre(String recherche) {
        try (Connection c = DatabaseConnection.get();
             PreparedStatement ps = c.prepareStatement(SQL_FIND_BY_TITRE)) {
            ps.setString(1, "%" + recherche + "%");
            try (ResultSet rs = ps.executeQuery()) {
                List<Livre> livres = new ArrayList<>();
                while (rs.next()) {
                    livres.add(mapper(rs));
                }
                return livres;
            }
        } catch (SQLException e) {
            throw new DAOException("Impossible de rechercher les livres", e);
        }
    }

    @Override
    public void save(Livre livre) {
        try (Connection c = DatabaseConnection.get();
             PreparedStatement ps = c.prepareStatement(SQL_INSERT)) {
            remplir(ps, livre);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Impossible d'ajouter le livre", e);
        }
    }

    @Override
    public void update(Long id, Livre livre) {
        try (Connection c = DatabaseConnection.get();
             PreparedStatement ps = c.prepareStatement(SQL_UPDATE)) {
            remplir(ps, livre);
            ps.setLong(6, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Impossible de modifier le livre " + id, e);
        }
    }

    @Override
    public void delete(Long id) {
        try (Connection c = DatabaseConnection.get();
             PreparedStatement ps = c.prepareStatement(SQL_DELETE)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Impossible de supprimer le livre " + id, e);
        }
    }

    // ---------- petites méthodes utilitaires ----------

    /** Remplit les 5 "?" communs à l'INSERT et à l'UPDATE. */
    private static void remplir(PreparedStatement ps, Livre l) throws SQLException {
        ps.setString(1, l.titre());
        ps.setString(2, l.auteur());
        ps.setInt(3, l.anneePublication());
        ps.setInt(4, l.exemplairesTotal());
        ps.setInt(5, l.exemplairesDisponibles());
    }

    /** Transforme la ligne courante du ResultSet en objet Livre. */
    private static Livre mapper(ResultSet rs) throws SQLException {
        return new Livre(
                rs.getLong("id"),
                rs.getString("titre"),
                rs.getString("auteur"),
                rs.getInt("annee_publication"),
                rs.getInt("exemplaires_total"),
                rs.getInt("exemplaires_disponibles"));
    }
}