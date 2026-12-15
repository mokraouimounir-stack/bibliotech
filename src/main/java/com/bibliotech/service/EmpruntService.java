package com.bibliotech.service;

import com.bibliotech.model.Emprunt;
import com.bibliotech.model.Etudiant;
import com.bibliotech.model.Livre;
import com.bibliotech.persistence.EmpruntRepository;
import com.bibliotech.persistence.Tx;
import jakarta.persistence.LockModeType;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Règles métier des emprunts : c'est ICI que vivent les transactions. */
public class EmpruntService {

    private final EmpruntRepository repo;

    public EmpruntService() {
        this(new EmpruntRepository());
    }

    public EmpruntService(EmpruntRepository repo) {
        this.repo = repo;
    }

    // ---------- lectures ----------

    public List<Emprunt> listerNonRendus() {
        return repo.findNonRendus();
    }

    public List<Emprunt> listerEnRetard() {
        return repo.findEnRetard();
    }

    public Optional<Emprunt> chercher(Long id) {
        return repo.findById(id);
    }

    // ---------- opérations métier (atomiques) ----------

    /**
     * Enregistre un emprunt, dans UNE SEULE transaction :
     * 1. vérifie que le livre et l'étudiant existent, et qu'il reste un exemplaire,
     * 2. retire 1 exemplaire disponible,
     * 3. crée l'emprunt.
     * Si quoi que ce soit échoue, Tx annule tout (rollback).
     */
    public Long enregistrerEmprunt(Long livreId, Long etudiantId, int dureeJours) {
        if (dureeJours <= 0) {
            throw new IllegalArgumentException("La durée de l'emprunt doit être positive.");
        }
        return Tx.inTransaction(em -> {
            // PESSIMISTIC_WRITE = "SELECT ... FOR UPDATE" : la correction du bonus 1 du TP
            // précédent (race condition Alice / Bob), version JPA.
            Livre livre = em.find(Livre.class, livreId, LockModeType.PESSIMISTIC_WRITE);
            Etudiant etudiant = em.find(Etudiant.class, etudiantId);

            if (livre == null) {
                throw new IllegalArgumentException("Livre inconnu : " + livreId);
            }
            if (etudiant == null) {
                throw new IllegalArgumentException("Étudiant inconnu : " + etudiantId);
            }
            if (livre.getExemplairesDisponibles() <= 0) {
                throw new LivreIndisponibleException(livreId);
            }

            livre.setExemplairesDisponibles(livre.getExemplairesDisponibles() - 1);   // UPDATE livre

            LocalDate aujourdhui = LocalDate.now();
            Emprunt emprunt = new Emprunt(livre, etudiant, aujourdhui, aujourdhui.plusDays(dureeJours));
            em.persist(emprunt);                                                       // INSERT emprunt
            em.flush();                      // envoie les requêtes maintenant, pour obtenir l'id
            return emprunt.getId();
        });
    }

    /**
     * Enregistre le retour, dans UNE SEULE transaction :
     * l'emprunt passe à RENDU et le livre regagne un exemplaire.
     */
    public void enregistrerRetour(Long empruntId) {
        Tx.inTransaction(em -> {
            Emprunt emprunt = em.find(Emprunt.class, empruntId);
            if (emprunt == null) {
                throw new IllegalArgumentException("Emprunt inconnu : " + empruntId);
            }
            if (emprunt.getStatut() == Emprunt.Statut.RENDU) {
                throw new IllegalStateException("Cet emprunt a déjà été rendu.");
            }

            emprunt.setDateRetourEffective(LocalDate.now());
            // Le retard éventuel se déduit des dates (getStatutDetaille()) :
            // en base on stocke simplement RENDU.
            emprunt.setStatut(Emprunt.Statut.RENDU);

            Livre livre = em.find(Livre.class, emprunt.getLivre().getId(), LockModeType.PESSIMISTIC_WRITE);
            livre.setExemplairesDisponibles(livre.getExemplairesDisponibles() + 1);
        });
    }
}
