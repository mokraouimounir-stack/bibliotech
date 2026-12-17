package com.bibliotech.service;

import com.bibliotech.model.Emprunt;
import com.bibliotech.model.Etudiant;
import com.bibliotech.model.Livre;
import com.bibliotech.persistence.EmpruntRepository;
import com.bibliotech.persistence.Tx;
import com.bibliotech.security.UserPrincipal;
import jakarta.persistence.LockModeType;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Règles métier des emprunts : c'est ICI que vivent les transactions
 * ET (TP3 - exercice 6) les règles d'autorisation "qui a le droit de faire quoi" :
 *  - un USER n'emprunte que pour lui-même, ne voit et ne rend que SES emprunts ;
 *  - un ADMIN peut tout faire.
 */
public class EmpruntService {

    private final EmpruntRepository repo;

    public EmpruntService() {
        this(new EmpruntRepository());
    }

    public EmpruntService(EmpruntRepository repo) {
        this.repo = repo;
    }

    // ======================= API sécurisée (utilisée par EmpruntResource) =======================

    /** GET /api/emprunts : ADMIN -> tous ; USER -> seulement les siens. */
    public List<Emprunt> listerVisibles(UserPrincipal courant, boolean estAdmin) {
        if (estAdmin) {
            return repo.findAll();
        }
        if (courant.getEtudiantId() == null) {
            return List.of();                        // utilisateur sans fiche étudiant : aucun emprunt
        }
        return repo.findByEtudiant(courant.getEtudiantId());
    }

    /** GET /api/emprunts/{id} : 404 si inconnu, 403 si c'est l'emprunt d'un autre étudiant. */
    public Emprunt chercherVisible(Long id, UserPrincipal courant, boolean estAdmin) {
        Emprunt emprunt = repo.findById(id)
                .orElseThrow(() -> new NotFoundException("Emprunt inconnu : " + id));
        verifierProprietaire(emprunt, courant, estAdmin, "consulter");
        return emprunt;
    }

    /** POST /api/emprunts : un USER ne peut emprunter que pour lui-même (sinon 403). */
    public Long enregistrerEmprunt(Long livreId, Long etudiantId, int dureeJours,
                                   UserPrincipal courant, boolean estAdmin) {
        if (!estAdmin && !Objects.equals(etudiantId, courant.getEtudiantId())) {
            throw new ForbiddenException("Un USER ne peut emprunter que pour lui-même.");   // -> 403
        }
        return enregistrerEmprunt(livreId, etudiantId, dureeJours);
    }

    /** POST /api/emprunts/{id}/retour : un USER ne peut rendre que ses propres emprunts (sinon 403). */
    public Emprunt enregistrerRetour(Long empruntId, UserPrincipal courant, boolean estAdmin) {
        Emprunt emprunt = repo.findById(empruntId)
                .orElseThrow(() -> new NotFoundException("Emprunt inconnu : " + empruntId));
        verifierProprietaire(emprunt, courant, estAdmin, "rendre");
        return enregistrerRetour(empruntId);
    }

    private static void verifierProprietaire(Emprunt emprunt, UserPrincipal courant,
                                             boolean estAdmin, String action) {
        if (estAdmin) {
            return;
        }
        Long proprietaire = emprunt.getEtudiant().getId();
        if (!Objects.equals(proprietaire, courant.getEtudiantId())) {
            throw new ForbiddenException("Vous ne pouvez pas " + action
                    + " l'emprunt d'un autre étudiant.");                                    // -> 403
        }
    }

    // ======================= lectures "techniques" =======================

    public List<Emprunt> listerTous() {
        return repo.findAll();
    }

    public List<Emprunt> listerPourEtudiant(Long etudiantId) {
        return repo.findByEtudiant(etudiantId);
    }

    public List<Emprunt> listerNonRendus() {
        return repo.findNonRendus();
    }

    public List<Emprunt> listerEnRetard() {
        return repo.findEnRetard();
    }

    public Optional<Emprunt> chercher(Long id) {
        return repo.findById(id);
    }

    // ======================= opérations métier (package-private : sans contrôle de droits) =======================

    /**
     * Enregistre un emprunt, dans UNE SEULE transaction :
     * 1. vérifie que le livre et l'étudiant existent (sinon 404), et qu'il reste un exemplaire (sinon 409),
     * 2. retire 1 exemplaire disponible,
     * 3. crée l'emprunt.
     * Verrou PESSIMISTE : quand il ne reste qu'un exemplaire, beaucoup d'étudiants peuvent le vouloir
     * en même temps -> on les fait attendre plutôt que d'en faire échouer la plupart.
     */
    Long enregistrerEmprunt(Long livreId, Long etudiantId, int dureeJours) {
        if (dureeJours <= 0) {
            throw new IllegalArgumentException("La durée de l'emprunt doit être positive.");
        }
        return Tx.inTransaction(em -> {
            Livre livre = em.find(Livre.class, livreId, LockModeType.PESSIMISTIC_WRITE);
            Etudiant etudiant = em.find(Etudiant.class, etudiantId);

            if (livre == null) {
                throw new NotFoundException("Livre inconnu : " + livreId);          // -> 404
            }
            if (etudiant == null) {
                throw new NotFoundException("Étudiant inconnu : " + etudiantId);    // -> 404
            }
            if (livre.getExemplairesDisponibles() <= 0) {
                throw new LivreIndisponibleException(livreId);                      // -> 409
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
     * Verrou OPTIMISTE (@Version sur Livre) : si deux retours du même livre se croisent,
     * le second commit trouve une version périmée -> OptimisticLockException -> 409
     * (au lieu d'écraser silencieusement le compteur : "lost update").
     */
    Emprunt enregistrerRetour(Long empruntId) {
        Tx.inTransaction(em -> {
            Emprunt emprunt = em.find(Emprunt.class, empruntId);
            if (emprunt == null) {
                throw new NotFoundException("Emprunt inconnu : " + empruntId);      // -> 404
            }
            if (emprunt.getStatut() == Emprunt.Statut.RENDU) {
                throw new IllegalStateException("Cet emprunt a déjà été rendu.");   // -> 409
            }

            emprunt.setDateRetourEffective(LocalDate.now());
            emprunt.setStatut(Emprunt.Statut.RENDU);

            Livre livre = emprunt.getLivre();          // UPDATE ... WHERE id = ? AND version = ?
            livre.setExemplairesDisponibles(livre.getExemplairesDisponibles() + 1);
        });
        // Rechargement HORS transaction, avec JOIN FETCH : le DTO pourra lire livre et étudiant
        return repo.findById(empruntId)
                   .orElseThrow(() -> new NotFoundException("Emprunt inconnu : " + empruntId));
    }
}