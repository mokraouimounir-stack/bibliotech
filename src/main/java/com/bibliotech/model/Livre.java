package com.bibliotech.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

/** Un livre du catalogue : entité JPA mappée sur la table "livre". */
@Entity
@Table(name = "livre")
public class Livre {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // id généré par PostgreSQL (BIGSERIAL)
    private Long id;

    @NotBlank(message = "Le titre est obligatoire.")
    @Size(max = 255, message = "Le titre ne doit pas dépasser 255 caractères.")
    @Column(nullable = false)
    private String titre;

    @NotBlank(message = "L'auteur est obligatoire.")
    @Size(max = 255, message = "L'auteur ne doit pas dépasser 255 caractères.")
    @Column(nullable = false)
    private String auteur;

    @Min(value = 1500, message = "L'année doit être au moins 1500.")
    @Max(value = 2100, message = "L'année ne peut pas dépasser 2100.")
    @Column(name = "annee_publication", nullable = false)
    private int anneePublication;

    @Min(value = 0, message = "Le nombre d'exemplaires ne peut pas être négatif.")
    @Column(name = "exemplaires_total", nullable = false)
    private int exemplairesTotal;

    @Min(value = 0, message = "Le nombre de disponibles ne peut pas être négatif.")
    @Column(name = "exemplaires_disponibles", nullable = false)
    private int exemplairesDisponibles;

    /** Côté "inverse" de la relation : la clé étrangère est dans la table emprunt. */
    @OneToMany(mappedBy = "livre", fetch = FetchType.LAZY,
               cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Emprunt> emprunts = new ArrayList<>();

    /** Constructeur vide : obligatoire pour JPA (il crée l'objet puis le remplit). */
    protected Livre() {
    }

    public Livre(String titre, String auteur, int anneePublication, int exemplairesTotal) {
        this.titre = titre;
        this.auteur = auteur;
        this.anneePublication = anneePublication;
        this.exemplairesTotal = exemplairesTotal;
        this.exemplairesDisponibles = exemplairesTotal;
    }

    // ---------- getters / setters ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }

    public String getAuteur() { return auteur; }
    public void setAuteur(String auteur) { this.auteur = auteur; }

    public int getAnneePublication() { return anneePublication; }
    public void setAnneePublication(int anneePublication) { this.anneePublication = anneePublication; }

    public int getExemplairesTotal() { return exemplairesTotal; }
    public void setExemplairesTotal(int exemplairesTotal) { this.exemplairesTotal = exemplairesTotal; }

    public int getExemplairesDisponibles() { return exemplairesDisponibles; }
    public void setExemplairesDisponibles(int exemplairesDisponibles) { this.exemplairesDisponibles = exemplairesDisponibles; }

    public List<Emprunt> getEmprunts() { return emprunts; }
}