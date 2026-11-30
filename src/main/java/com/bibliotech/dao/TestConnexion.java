package com.bibliotech.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;

public class TestConnexion {

    public static void main(String[] args) throws SQLException {
        String sql = "SELECT * FROM livre WHERE id < ?";

        try (Connection c = DatabaseConnection.get();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setInt(1, 4);

            try (ResultSet result = ps.executeQuery()) {
                ResultSetMetaData meta = result.getMetaData();

                System.out.println("\n** Colonnes de la table livre **");
                for (int i = 1; i <= meta.getColumnCount(); i++) {
                    System.out.println(meta.getColumnName(i).toUpperCase()
                            + "\t" + meta.getColumnTypeName(i).toUpperCase()
                            + "\t" + meta.getColumnClassName(i));
                }

                System.out.println("\n** Lignes **");
                while (result.next()) {
                    for (int i = 1; i <= meta.getColumnCount(); i++) {
                        System.out.print(String.valueOf(result.getObject(i)) + "\t| ");
                    }
                    System.out.println("\n---------------------------------------");
                }
            }
        }
    }
}
