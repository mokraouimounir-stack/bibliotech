package com.bibliotech.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

/** Un étudiant inscrit : entité JPA mappée sur la table "etudiant". */
@Entity
@Table(name = "etudiant")
public class Etudiant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Le numéro étudiant est obligatoire.")
    @Pattern(regexp = "[A-Z]{2}\\d{6}", message = "Le numéro doit avoir le format AA999999.")
    @Column(name = "numero_etudiant", unique = true, nullable = false, length = 8)
    private String numeroEtudiant;

    @NotBlank(message = "Le nom est obligatoire.")
    @Size(max = 120)
    @Column(nullable = false)
    private String nom;

    @NotBlank(message = "Le prénom est obligatoire.")
    @Size(max = 120)
    @Column(nullable = false)
    private String prenom;

    @NotBlank(message = "L'email est obligatoire.")
    @Email(message = "L'email n'est pas valide.")
    @Column(nullable = false)
    private String email;

    @OneToMany(mappedBy = "etudiant", fetch = FetchType.LAZY)
    private List<Emprunt> emprunts = new ArrayList<>();

    protected Etudiant() {
    }

    public Etudiant(String numeroEtudiant, String nom, String prenom, String email) {
        this.numeroEtudiant = numeroEtudiant;
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
    }

    // ---------- getters / setters ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNumeroEtudiant() { return numeroEtudiant; }
    public void setNumeroEtudiant(String numeroEtudiant) { this.numeroEtudiant = numeroEtudiant; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public List<Emprunt> getEmprunts() { return emprunts; }

    /** "Prénom Nom", pratique pour l'affichage. */
    public String getNomComplet() { return prenom + " " + nom; }
}