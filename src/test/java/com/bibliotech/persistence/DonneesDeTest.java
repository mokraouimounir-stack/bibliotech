package com.bibliotech.persistence;

import com.bibliotech.model.Etudiant;
import com.bibliotech.model.Livre;
import com.bibliotech.model.Utilisateur;
import com.bibliotech.security.PasswordHasher;

import java.util.List;

/**
 * Jeu de données des tests d'intégration (exercice 7.3), dans la base H2 en mémoire :
 * 3 livres, 2 étudiants, 2 utilisateurs (alice = USER liée à un étudiant,
 * admin = ADMIN "bibliothécaire" sans étudiant), aucun emprunt.
 * Mot de passe des deux comptes : "secret".
 */
public final class DonneesDeTest {

    public static final String MOT_DE_PASSE = "secret";

    /** Ce que le jeu de données a créé (avec les id générés), pour que les tests s'en servent. */
    public record Jeu(List<Livre> livres, Etudiant alice, Etudiant bob,
                      Utilisateur compteAlice, Utilisateur compteAdmin) {
    }

    private DonneesDeTest() {
    }

    /**
     * À appeler AVANT tout accès à JPA (dans un @BeforeAll) :
     * JpaUtil utilisera la base H2 "bibliotechTestPU" au lieu de PostgreSQL.
     */
    public static void activerBaseDeTest() {
        System.setProperty(JpaUtil.PROPRIETE_UNITE, "bibliotechTestPU");
    }

    /** Vide toutes les tables (ordre : d'abord ce qui référence les autres). */
    public static void viderTout() {
        Tx.inTransaction(em -> {
            em.createQuery("DELETE FROM Emprunt").executeUpdate();

            // em.remove (et non DELETE en masse) : supprime aussi les lignes de utilisateur_role
            em.createQuery("SELECT u FROM Utilisateur u", Utilisateur.class)
              .getResultList()
              .forEach(em::remove);
            // em.remove est DIFFÉRÉ jusqu'au commit, alors qu'un DELETE en masse part tout de suite :
            // on force l'envoi des suppressions MAINTENANT, avant de supprimer les étudiants
            // (sinon : violation de la clé étrangère utilisateur.etudiant_id -> etudiant.id).
            em.flush();

            em.createQuery("DELETE FROM Livre").executeUpdate();
            em.createQuery("DELETE FROM Etudiant").executeUpdate();
        });
    }

    /** Vide la base puis insère le jeu de données, en passant par les repositories. */
    public static Jeu charger() {
        viderTout();

        LivreRepository livres = new LivreRepository();
        EtudiantRepository etudiants = new EtudiantRepository();
        UtilisateurRepository utilisateurs = new UtilisateurRepository();

        // --- 3 livres ---
        List<Livre> lesLivres = List.of(
                livres.save(Livre.builder().titre("Clean Code").auteur("Robert C. Martin")
                                 .anneePublication(2008).exemplairesTotal(3).build()),
                livres.save(Livre.builder().titre("Effective Java").auteur("Joshua Bloch")
                                 .anneePublication(2018).exemplairesTotal(1).build()),
                livres.save(Livre.builder().titre("Design Patterns").auteur("Erich Gamma et al.")
                                 .anneePublication(1994).exemplairesTotal(2).build()));

        // --- 2 étudiants ---
        Etudiant alice = etudiants.save(
                new Etudiant("ET123456", "Martin", "Alice", "alice.martin@etu.univ.fr"));
        Etudiant bob = etudiants.save(
                new Etudiant("ET234567", "Durand", "Bob", "bob.durand@etu.univ.fr"));

        // --- 2 utilisateurs ---
        Utilisateur compteAlice = new Utilisateur("alice", PasswordHasher.hash(MOT_DE_PASSE), alice);
        compteAlice.ajouterRole("USER");
        compteAlice = utilisateurs.save(compteAlice);

        Utilisateur compteAdmin = new Utilisateur("admin", PasswordHasher.hash(MOT_DE_PASSE), null);
        compteAdmin.ajouterRole("ADMIN");
        compteAdmin.ajouterRole("USER");
        compteAdmin = utilisateurs.save(compteAdmin);

        return new Jeu(lesLivres, alice, bob, compteAlice, compteAdmin);
    }
}