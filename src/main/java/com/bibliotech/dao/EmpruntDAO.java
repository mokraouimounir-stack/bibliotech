package com.bibliotech.dao;

import com.bibliotech.model.Emprunt;
import com.bibliotech.model.EmpruntDetail;
import com.bibliotech.model.StatutEmprunt;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Accès à la table "emprunt", avec la transaction "emprunter" (C.3). */
public class EmpruntDAO implements GenericDAO<Emprunt, Long> {

    private static final String SQL_FIND_ALL =
            "SELECT * FROM emprunt ORDER BY date_emprunt DESC";
    private static final String SQL_FIND_BY_ID =
            "SELECT * FROM emprunt WHERE id = ?";
    private static final String SQL_FIND_EN_RETARD =
            "SELECT * FROM emprunt WHERE date_retour_effective IS NULL AND date_retour_prevue < ? "
          + "ORDER BY date_retour_prevue";
    private static final String SQL_FIND_EN_COURS_DETAILS =
            "SELECT e.*, l.titre, et.prenom, et.nom FROM emprunt e "
          + "JOIN livre l ON l.id = e.livre_id "
          + "JOIN etudiant et ON et.id = e.etudiant_id "
          + "WHERE e.date_retour_effective IS NULL "
          + "ORDER BY e.date_retour_prevue";
    private static final String SQL_INSERT =
            "INSERT INTO emprunt (livre_id, etudiant_id, date_emprunt, date_retour_prevue, "
          + "date_retour_effective, statut) VALUES (?, ?, ?, ?, ?, ?)";
    private static final String SQL_UPDATE =
            "UPDATE emprunt SET livre_id = ?, etudiant_id = ?, date_emprunt = ?, date_retour_prevue = ?, "
          + "date_retour_effective = ?, statut = ? WHERE id = ?";
    private static final String SQL_DELETE =
            "DELETE FROM emprunt WHERE id = ?";

    // Requêtes de la transaction "emprunter"
    // BONUS 1 : "FOR UPDATE" verrouille la ligne du livre jusqu'au commit/rollback.
    // Un 2e emprunt simultané sur le même livre ATTEND ici, puis lit le vrai stock.
    private static final String SQL_LIRE_STOCK =
            "SELECT exemplaires_disponibles FROM livre WHERE id = ? FOR UPDATE";
    private static final String SQL_DECREMENTER =
            "UPDATE livre SET exemplaires_disponibles = exemplaires_disponibles - 1 WHERE id = ?";

    // Requêtes de la transaction "rendre"
    private static final String SQL_LIRE_EMPRUNT =
            "SELECT livre_id, date_retour_effective FROM emprunt WHERE id = ?";
    private static final String SQL_MARQUER_RENDU =
            "UPDATE emprunt SET date_retour_effective = ?, statut = 'RENDU' WHERE id = ?";
    private static final String SQL_INCREMENTER =
            "UPDATE livre SET exemplaires_disponibles = exemplaires_disponibles + 1 WHERE id = ?";

    // ================= CRUD (GenericDAO) =================

    @Override
    public List<Emprunt> findAll() {
        try (Connection c = DatabaseConnection.get();
             PreparedStatement ps = c.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = ps.executeQuery()) {
            return lireTous(rs);
        } catch (SQLException e) {
            throw new DAOException("Impossible de lister les emprunts", e);
        }
    }

    @Override
    public Optional<Emprunt> findById(Long id) {
        try (Connection c = DatabaseConnection.get();
             PreparedStatement ps = c.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapper(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DAOException("Impossible de lire l'emprunt " + id, e);
        }
    }

    @Override
    public void save(Emprunt e) {
        try (Connection c = DatabaseConnection.get();
             PreparedStatement ps = c.prepareStatement(SQL_INSERT)) {
            remplir(ps, e);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DAOException("Impossible d'ajouter l'emprunt", ex);
        }
    }

    @Override
    public void update(Long id, Emprunt e) {
        try (Connection c = DatabaseConnection.get();
             PreparedStatement ps = c.prepareStatement(SQL_UPDATE)) {
            remplir(ps, e);
            ps.setLong(7, id);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new DAOException("Impossible de modifier l'emprunt " + id, ex);
        }
    }

    @Override
    public void delete(Long id) {
        try (Connection c = DatabaseConnection.get();
             PreparedStatement ps = c.prepareStatement(SQL_DELETE)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Impossible de supprimer l'emprunt " + id, e);
        }
    }

    // ================= Méthode demandée en C.2 =================

    /** Emprunts dont la date de retour prévue est passée et qui ne sont pas rendus. */
    public List<Emprunt> findEnRetard() {
        try (Connection c = DatabaseConnection.get();
             PreparedStatement ps = c.prepareStatement(SQL_FIND_EN_RETARD)) {
            ps.setObject(1, LocalDate.now());
            try (ResultSet rs = ps.executeQuery()) {
                return lireTous(rs);
            }
        } catch (SQLException e) {
            throw new DAOException("Impossible de lister les emprunts en retard", e);
        }
    }

    // ================= Pour la page /emprunts (Partie B) =================

    /** Emprunts non rendus, avec le titre du livre et le nom de l'étudiant. */
    public List<EmpruntDetail> findEnCoursAvecDetails() {
        try (Connection c = DatabaseConnection.get();
             PreparedStatement ps = c.prepareStatement(SQL_FIND_EN_COURS_DETAILS);
             ResultSet rs = ps.executeQuery()) {
            List<EmpruntDetail> liste = new ArrayList<>();
            while (rs.next()) {
                liste.add(new EmpruntDetail(mapper(rs), rs.getString("titre"),
                        rs.getString("prenom") + " " + rs.getString("nom")));
            }
            return liste;
        } catch (SQLException e) {
            throw new DAOException("Impossible de lister les emprunts en cours", e);
        }
    }

    // ================= C.3 : transaction "emprunter" =================

    /**
     * Dans UNE SEULE transaction :
     * 1. vérifie que le livre existe et qu'il reste un exemplaire (ligne verrouillée : FOR UPDATE),
     * 2. retire 1 exemplaire disponible,
     * 3. ajoute l'emprunt (statut EN_COURS).
     * Si une étape échoue, tout est annulé (rollback).
     */
    public void enregistrerEmprunt(long livreId, long etudiantId, int dureeJours) {
        try (Connection conn = DatabaseConnection.get()) {
            conn.setAutoCommit(false);              // début de la transaction
            try {
                // 1. Vérification du stock (la ligne du livre est verrouillée jusqu'au commit)
                int disponibles;
                try (PreparedStatement ps = conn.prepareStatement(SQL_LIRE_STOCK)) {
                    ps.setLong(1, livreId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException("Livre introuvable : " + livreId);
                        }
                        disponibles = rs.getInt("exemplaires_disponibles");
                    }
                }
                if (disponibles <= 0) {
                    throw new LivreIndisponibleException(livreId);
                }

                apresVerificationStock();           // ne fait rien (sauf dans le test du bonus 1)

                // 2. On retire un exemplaire
                try (PreparedStatement ps = conn.prepareStatement(SQL_DECREMENTER)) {
                    ps.setLong(1, livreId);
                    ps.executeUpdate();
                }

                // 3. On ajoute l'emprunt
                LocalDate aujourdhui = LocalDate.now();
                LocalDate limite = aujourdhui.plusDays(dureeJours);
                Emprunt nouvel = new Emprunt(0, livreId, etudiantId, aujourdhui, limite, null,
                        new StatutEmprunt.EnCours(limite));
                try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT)) {
                    remplir(ps, nouvel);
                    ps.executeUpdate();
                }

                conn.commit();                      // tout s'est bien passé : on valide (et on libère le verrou)
            } catch (SQLException | RuntimeException e) {
                conn.rollback();                    // une erreur : on annule TOUT (et on libère le verrou)
                throw e;
            }
        } catch (SQLException e) {
            throw new DAOException("Impossible d'enregistrer l'emprunt", e);
        }
    }

    // ================= Retour d'un livre =================

    /** Marque l'emprunt comme rendu et remet 1 exemplaire disponible, en une transaction. */
    public void enregistrerRetour(long empruntId) {
        try (Connection conn = DatabaseConnection.get()) {
            conn.setAutoCommit(false);
            try {
                long livreId;
                try (PreparedStatement ps = conn.prepareStatement(SQL_LIRE_EMPRUNT)) {
                    ps.setLong(1, empruntId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException("Emprunt introuvable : " + empruntId);
                        }
                        if (rs.getObject("date_retour_effective") != null) {
                            throw new IllegalStateException("Cet emprunt a déjà été rendu.");
                        }
                        livreId = rs.getLong("livre_id");
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(SQL_MARQUER_RENDU)) {
                    ps.setObject(1, LocalDate.now());
                    ps.setLong(2, empruntId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(SQL_INCREMENTER)) {
                    ps.setLong(1, livreId);
                    ps.executeUpdate();
                }
                conn.commit();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DAOException("Impossible d'enregistrer le retour", e);
        }
    }

    // ================= Bonus 1 =================

    /** Ne fait rien en temps normal. Le test du bonus 1 le redéfinit pour ralentir l'emprunt. */
    protected void apresVerificationStock() {
    }

    // ================= utilitaires =================

    private static void remplir(PreparedStatement ps, Emprunt e) throws SQLException {
        ps.setLong(1, e.livreId());
        ps.setLong(2, e.etudiantId());
        ps.setObject(3, e.dateEmprunt());
        ps.setObject(4, e.dateRetourPrevue());
        if (e.dateRetourEffective() != null) {
            ps.setObject(5, e.dateRetourEffective());
        } else {
            ps.setNull(5, Types.DATE);
        }
        ps.setString(6, e.dateRetourEffective() != null ? "RENDU" : "EN_COURS");
    }

    private static List<Emprunt> lireTous(ResultSet rs) throws SQLException {
        List<Emprunt> liste = new ArrayList<>();
        while (rs.next()) {
            liste.add(mapper(rs));
        }
        return liste;
    }

    /** Transforme une ligne en Emprunt, en recalculant le statut à partir des dates. */
    private static Emprunt mapper(ResultSet rs) throws SQLException {
        LocalDate prevue = rs.getObject("date_retour_prevue", LocalDate.class);
        LocalDate effective = rs.getObject("date_retour_effective", LocalDate.class);
        return new Emprunt(
                rs.getLong("id"),
                rs.getLong("livre_id"),
                rs.getLong("etudiant_id"),
                rs.getObject("date_emprunt", LocalDate.class),
                prevue,
                effective,
                calculerStatut(prevue, effective));
    }

    /** EN_RETARD n'est pas stocké en base : il dépend de la date du jour, on le calcule. */
    static StatutEmprunt calculerStatut(LocalDate prevue, LocalDate effective) {
        if (effective != null) {
            long retard = Math.max(0, ChronoUnit.DAYS.between(prevue, effective));
            return new StatutEmprunt.Rendu(effective, retard > 0, retard);
        }
        long retard = ChronoUnit.DAYS.between(prevue, LocalDate.now());
        return retard > 0 ? new StatutEmprunt.EnRetard(prevue, retard)
                          : new StatutEmprunt.EnCours(prevue);
    }
}