package com.bibliotech.model;

import jakarta.json.bind.annotation.JsonbTransient;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

/** Un livre du catalogue, mappé sur la table "livre". */
@Entity
@Table(name = "livre")
public class Livre {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Le titre est obligatoire.")
    @Size(max = 255, message = "Le titre ne doit pas dépasser 255 caractères.")
    @Column(name = "titre", nullable = false)
    private String titre;

    @NotBlank(message = "L'auteur est obligatoire.")
    @Size(max = 255, message = "L'auteur ne doit pas dépasser 255 caractères.")
    @Column(name = "auteur", nullable = false)
    private String auteur;

    @Min(value = 1450, message = "L'année doit être supérieure ou égale à 1450.")
    @Max(value = 2100, message = "L'année doit être inférieure ou égale à 2100.")
    @Column(name = "annee_publication")
    private int anneePublication;

    @Min(value = 1, message = "Il faut au moins 1 exemplaire.")
    @Column(name = "exemplaires_total", nullable = false)
    private int exemplairesTotal;

    @Min(value = 0, message = "Le nombre de disponibles ne peut pas être négatif.")
    @Column(name = "exemplaires_disponibles", nullable = false)
    private int exemplairesDisponibles;

    /**
     * TP3 - exercice 6 : verrouillage OPTIMISTE.
     * Hibernate ajoute "WHERE version = ?" à chaque UPDATE et incrémente la version.
     * Si une autre transaction a modifié la ligne entre-temps, 0 ligne n'est mise à jour
     * -> OptimisticLockException -> 409 Conflict (au lieu de perdre une mise à jour).
     */
    @Version
    @Column(name = "version", nullable = false)
    private long version;

    /**
     * Côté "inverse" de la relation : c'est Emprunt.livre qui possède la clé étrangère.
     * LAZY : les emprunts ne sont chargés que si on les demande.
     */
    @JsonbTransient   // 7.3 : coupe le cycle Livre -> Emprunt -> Livre en JSON
    @OneToMany(mappedBy = "livre", fetch = FetchType.LAZY,
               cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Emprunt> emprunts = new ArrayList<>();

    /** Constructeur vide obligatoire pour JPA. */
    protected Livre() {
    }

    /** Un livre neuf : tous ses exemplaires sont disponibles. */
    public Livre(String titre, String auteur, int anneePublication, int exemplairesTotal) {
        this.titre = titre;
        this.auteur = auteur;
        this.anneePublication = anneePublication;
        this.exemplairesTotal = exemplairesTotal;
        this.exemplairesDisponibles = exemplairesTotal;
    }

    // ---------- getters / setters ----------

    public Long getId() {
        return id;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public String getAuteur() {
        return auteur;
    }

    public void setAuteur(String auteur) {
        this.auteur = auteur;
    }

    public int getAnneePublication() {
        return anneePublication;
    }

    public void setAnneePublication(int anneePublication) {
        this.anneePublication = anneePublication;
    }

    public int getExemplairesTotal() {
        return exemplairesTotal;
    }

    public void setExemplairesTotal(int exemplairesTotal) {
        this.exemplairesTotal = exemplairesTotal;
    }

    public int getExemplairesDisponibles() {
        return exemplairesDisponibles;
    }

    public void setExemplairesDisponibles(int exemplairesDisponibles) {
        this.exemplairesDisponibles = exemplairesDisponibles;
    }

    /** Pas de setter : c'est Hibernate, et lui seul, qui fait évoluer la version. */
    public long getVersion() {
        return version;
    }

    @JsonbTransient   // 7.3 : Yasson lit les getters, on le met aussi ici
    public List<Emprunt> getEmprunts() {
        return emprunts;
    }

    @Override
    public String toString() {
        return "Livre{id=" + id + ", titre='" + titre + "', auteur='" + auteur + "'}";
    }

    // ===================== TP3 - 2.6 : pattern Builder =====================

    /** Point d'entrée : Livre.builder().titre("...").auteur("...")...build() */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Construit un Livre étape par étape, avec des noms explicites
     * (plus lisible qu'un constructeur à 4 paramètres dont 2 sont des int).
     */
    public static final class Builder {

        private String titre;
        private String auteur;
        private int anneePublication;
        private int exemplairesTotal = 1;      // valeur par défaut raisonnable

        private Builder() {
        }

        public Builder titre(String titre) {
            this.titre = titre;
            return this;
        }

        public Builder auteur(String auteur) {
            this.auteur = auteur;
            return this;
        }

        public Builder anneePublication(int anneePublication) {
            this.anneePublication = anneePublication;
            return this;
        }

        public Builder exemplairesTotal(int exemplairesTotal) {
            this.exemplairesTotal = exemplairesTotal;
            return this;
        }

        /** Crée le livre : un livre neuf a tous ses exemplaires disponibles. */
        public Livre build() {
            return new Livre(titre, auteur, anneePublication, exemplairesTotal);
        }
    }
}