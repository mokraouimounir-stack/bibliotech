package com.bibliotech.service;

import com.bibliotech.model.Livre;
import com.bibliotech.model.ValidationException;
import com.bibliotech.persistence.LivreRepository;
import com.bibliotech.persistence.Tx;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Règles métier du catalogue. La couche REST (LivreResource) ne parle QU'À cette classe.
 * TP3 - exercice 6 : les écritures vérifient AUSSI le rôle ADMIN ici (defense in depth),
 * même si @RolesAllowed("ADMIN") le fait déjà dans la ressource.
 */
public class LivreService {

    private static final Validator VALIDATOR =
            Validation.buildDefaultValidatorFactory().getValidator();

    /** Taille de page maximale : un client ne peut pas demander 1 million de livres d'un coup. */
    public static final int TAILLE_MAX = 100;

    private final LivreRepository repo;

    public LivreService() {
        this(new LivreRepository());
    }

    /** Constructeur utilisé par les tests (on peut lui passer un faux repository). */
    public LivreService(LivreRepository repo) {
        this.repo = repo;
    }

    // ---------- lectures (tout utilisateur connecté) ----------

    public List<Livre> lister() {
        return repo.findAll();
    }

    /** TP3 : liste paginée (page commence à 0). */
    public List<Livre> lister(int page, int size) {
        return repo.findAll(pageValide(page), tailleValide(size));
    }

    public List<Livre> rechercher(String motCle) {
        return repo.rechercher(motCle);
    }

    /** TP3 : recherche paginée. */
    public List<Livre> rechercher(String motCle, int page, int size) {
        return repo.rechercher(motCle, pageValide(page), tailleValide(size));
    }

    public Optional<Livre> chercher(Long id) {
        return repo.findById(id);
    }

    /**
     * Nombre d'emprunts en cours pour chaque livre (id du livre -> nombre).
     * versionNaive = true : démonstration du problème n+1 (TP JPA, exercice 7.2).
     */
    public Map<Long, Long> empruntsEnCoursParLivre(boolean versionNaive) {
        return versionNaive ? repo.compterEmpruntsEnCoursNaif() : repo.compterEmpruntsEnCours();
    }

    // ---------- écritures : réservées aux ADMIN (exercice 6) ----------

    public Livre creer(Livre livre, boolean estAdmin) {
        exigerAdmin(estAdmin, "créer un livre");
        return creer(livre);
    }

    public Livre modifier(Long id, String titre, String auteur, int annee, int total, int disponibles,
                          boolean estAdmin) {
        exigerAdmin(estAdmin, "modifier un livre");
        return modifier(id, titre, auteur, annee, total, disponibles);
    }

    public void supprimer(Long id, boolean estAdmin) {
        exigerAdmin(estAdmin, "supprimer un livre");
        supprimer(id);
    }

    private static void exigerAdmin(boolean estAdmin, String action) {
        if (!estAdmin) {
            throw new ForbiddenException("Seul un ADMIN peut " + action + ".");   // -> 403
        }
    }

    // ---------- implémentations (package-private : utilisées par les tests du package) ----------

    /** Règle métier : un livre neuf a tous ses exemplaires disponibles. */
    Livre creer(Livre livre) {
        livre.setExemplairesDisponibles(livre.getExemplairesTotal());
        valider(livre);
        return repo.save(livre);                 // save() ouvre sa propre transaction
    }

    /**
     * Modification : on charge le livre DANS la transaction, on change ses champs,
     * et Hibernate détecte tout seul les changements au commit (dirty checking).
     * Grâce à @Version, une modification concurrente provoque une OptimisticLockException (409).
     */
    Livre modifier(Long id, String titre, String auteur, int annee, int total, int disponibles) {
        return Tx.inTransaction(em -> {
            Livre livre = em.find(Livre.class, id);
            if (livre == null) {
                throw new NotFoundException("Livre introuvable : " + id);      // -> 404
            }
            livre.setTitre(titre);
            livre.setAuteur(auteur);
            livre.setAnneePublication(annee);
            livre.setExemplairesTotal(total);
            livre.setExemplairesDisponibles(disponibles);
            valider(livre);                      // si invalide : exception -> rollback
            return livre;
        });
    }

    /** Suppression : 404 si le livre n'existe pas (au lieu de "réussir" sans rien faire). */
    void supprimer(Long id) {
        if (repo.findById(id).isEmpty()) {
            throw new NotFoundException("Livre introuvable : " + id);
        }
        repo.deleteById(id);
    }

    // ---------- validation ----------

    /**
     * Vérifie les annotations Bean Validation (@NotBlank, @Min...) + la règle
     * "disponibles <= total", et lève une ValidationException avec un message par champ.
     */
    public static void valider(Livre livre) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        for (ConstraintViolation<Livre> v : VALIDATOR.validate(livre)) {
            erreurs.putIfAbsent(v.getPropertyPath().toString(), v.getMessage());
        }
        if (livre.getExemplairesDisponibles() > livre.getExemplairesTotal()) {
            erreurs.putIfAbsent("exemplairesDisponibles",
                    "Les disponibles ne peuvent pas dépasser le total.");
        }
        if (!erreurs.isEmpty()) {
            throw new ValidationException(erreurs);
        }
    }

    // ---------- pagination : on borne les valeurs envoyées par le client ----------

    private static int pageValide(int page) {
        return Math.max(page, 0);
    }

    private static int tailleValide(int size) {
        return Math.min(Math.max(size, 1), TAILLE_MAX);
    }
}