package com.bibliotech.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.util.HashSet;
import java.util.Set;

/**
 * Compte de connexion (table "utilisateur") : porte la dimension AUTHENTIFICATION
 * (login, hash BCrypt, rôles). L'Etudiant reste l'entité MÉTIER.
 * Lien optionnel : un bibliothécaire (ADMIN) n'est pas un étudiant -> etudiant = null.
 * Cette entité n'est JAMAIS renvoyée telle quelle par l'API (elle contient le hash).
 */
@Entity
@Table(name = "utilisateur")
public class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String login;

    /** Hash BCrypt ("$2a$10$..."), jamais le mot de passe en clair. */
    @Column(nullable = false)
    private String password;

    /** Étudiant lié (null pour un bibliothécaire). */
    @OneToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "etudiant_id", unique = true)
    private Etudiant etudiant;

    @Column(nullable = false)
    private boolean actif = true;

    /** Rôles ("USER", "ADMIN") stockés dans la table utilisateur_role. EAGER : toujours utiles au login. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "utilisateur_role",
                     joinColumns = @JoinColumn(name = "utilisateur_id"))
    @Column(name = "role", nullable = false, length = 20)
    private Set<String> roles = new HashSet<>();

    /** Constructeur vide obligatoire pour JPA. */
    protected Utilisateur() {
    }

    public Utilisateur(String login, String passwordHash, Etudiant etudiant) {
        this.login = login;
        this.password = passwordHash;
        this.etudiant = etudiant;
    }

    // ---------- getters / setters ----------

    public Long getId() { return id; }

    public String getLogin() { return login; }

    public String getPassword() { return password; }
    public void setPassword(String passwordHash) { this.password = passwordHash; }

    public Etudiant getEtudiant() { return etudiant; }
    public void setEtudiant(Etudiant etudiant) { this.etudiant = etudiant; }

    public boolean isActif() { return actif; }
    public void setActif(boolean actif) { this.actif = actif; }

    public Set<String> getRoles() { return roles; }

    public void ajouterRole(String role) { roles.add(role); }

    @Override
    public String toString() {
        return "Utilisateur{id=" + id + ", login='" + login + "', roles=" + roles + "}";   // jamais le hash
    }
}