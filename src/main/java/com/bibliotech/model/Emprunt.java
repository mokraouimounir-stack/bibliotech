package com.bibliotech.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Un emprunt : entité JPA mappée sur la table "emprunt" (côté PROPRIÉTAIRE des relations). */
@Entity
@Table(name = "emprunt")
public class Emprunt {

    /** Statut stocké en base (colonne VARCHAR "statut"). */
    public enum Statut { EN_COURS, RENDU, EN_RETARD }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "livre_id", nullable = false)
    private Livre livre;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "etudiant_id", nullable = false)
    private Etudiant etudiant;

    @Column(name = "date_emprunt", nullable = false)
    private LocalDate dateEmprunt;

    @Column(name = "date_retour_prevue", nullable = false)
    private LocalDate dateRetourPrevue;

    @Column(name = "date_retour_effective")
    private LocalDate dateRetourEffective;

    @Enumerated(EnumType.STRING)          // stocke "EN_COURS" / "RENDU" (et non 0 / 1)
    @Column(nullable = false, length = 20)
    private Statut statut = Statut.EN_COURS;

    protected Emprunt() {
    }

    public Emprunt(Livre livre, Etudiant etudiant, LocalDate dateEmprunt, LocalDate dateRetourPrevue) {
        this.livre = livre;
        this.etudiant = etudiant;
        this.dateEmprunt = dateEmprunt;
        this.dateRetourPrevue = dateRetourPrevue;
        this.statut = Statut.EN_COURS;
    }

    // ---------- getters / setters ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Livre getLivre() { return livre; }
    public void setLivre(Livre livre) { this.livre = livre; }

    public Etudiant getEtudiant() { return etudiant; }
    public void setEtudiant(Etudiant etudiant) { this.etudiant = etudiant; }

    public LocalDate getDateEmprunt() { return dateEmprunt; }
    public void setDateEmprunt(LocalDate dateEmprunt) { this.dateEmprunt = dateEmprunt; }

    public LocalDate getDateRetourPrevue() { return dateRetourPrevue; }
    public void setDateRetourPrevue(LocalDate dateRetourPrevue) { this.dateRetourPrevue = dateRetourPrevue; }

    public LocalDate getDateRetourEffective() { return dateRetourEffective; }
    public void setDateRetourEffective(LocalDate dateRetourEffective) { this.dateRetourEffective = dateRetourEffective; }

    public Statut getStatut() { return statut; }
    public void setStatut(Statut statut) { this.statut = statut; }

    // ---------- statut "riche" du TP précédent (calculé, NON stocké) ----------

    /**
     * Reconstruit la sealed interface StatutEmprunt (EnCours / Rendu / EnRetard) à partir des dates.
     * JPA ne sait pas stocker une sealed interface : on stocke l'enum, et on calcule celle-ci.
     */
    public StatutEmprunt getStatutDetaille() {
        if (dateRetourEffective != null) {
            long retard = Math.max(0, ChronoUnit.DAYS.between(dateRetourPrevue, dateRetourEffective));
            return new StatutEmprunt.Rendu(dateRetourEffective, retard > 0, retard);
        }
        long retard = ChronoUnit.DAYS.between(dateRetourPrevue, LocalDate.now());
        return retard > 0 ? new StatutEmprunt.EnRetard(dateRetourPrevue, retard)
                          : new StatutEmprunt.EnCours(dateRetourPrevue);
    }

    /** true si l'emprunt n'est pas rendu et que sa date limite est dépassée. */
    public boolean isEnRetard() {
        return getStatutDetaille() instanceof StatutEmprunt.EnRetard;
    }

    /** Pénalité actuelle, calculée avec le PenaliteCalculator du TP précédent. */
    public double getPenalite() {
        return PenaliteCalculator.calculerPenalite(getStatutDetaille());
    }
}