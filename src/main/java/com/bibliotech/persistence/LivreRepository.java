package com.bibliotech.persistence;

import com.bibliotech.model.Livre;
import jakarta.persistence.EntityManager;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Accès aux livres avec JPA : plus aucune ligne de SQL, seulement du JPQL. */
public class LivreRepository implements JpaRepository<Livre, Long> {

    @Override
    public List<Livre> findAll() {
        try (EntityManager em = JpaUtil.newEntityManager()) {
            return em.createQuery("SELECT l FROM Livre l ORDER BY l.titre", Livre.class)
                     .getResultList();
        }
    }

    @Override
    public Optional<Livre> findById(Long id) {
        try (EntityManager em = JpaUtil.newEntityManager()) {
            return Optional.ofNullable(em.find(Livre.class, id));
        }
    }

    @Override
    public Livre save(Livre livre) {
        return Tx.inTransaction(em -> {
            if (livre.getId() == null) {
                em.persist(livre);          // INSERT
                return livre;
            }
            return em.merge(livre);         // UPDATE
        });
    }

    @Override
    public void deleteById(Long id) {
        Tx.inTransaction(em -> {
            Livre livre = em.find(Livre.class, id);
            if (livre != null) {
                em.remove(livre);
            }
        });
    }

    /** Recherche par mot-clé dans le titre ou l'auteur (JPQL paramétré : pas d'injection possible). */
    public List<Livre> rechercher(String motCle) {
        try (EntityManager em = JpaUtil.newEntityManager()) {
            return em.createQuery("""
                    SELECT l FROM Livre l
                    WHERE LOWER(l.titre)  LIKE LOWER(CONCAT('%', :q, '%'))
                       OR LOWER(l.auteur) LIKE LOWER(CONCAT('%', :q, '%'))
                    ORDER BY l.titre
                    """, Livre.class)
                     .setParameter("q", motCle)
                     .getResultList();
        }
    }

    // ===================== Exercice 7.2 : le n+1 =====================

    /**
     * VERSION NAÏVE (démonstration du problème n+1) :
     * 1 requête pour les livres, puis 1 requête PAR livre pour charger ses emprunts (LAZY).
     */
    public Map<Long, Long> compterEmpruntsEnCoursNaif() {
        try (EntityManager em = JpaUtil.newEntityManager()) {
            List<Livre> livres = em.createQuery("SELECT l FROM Livre l", Livre.class)
                                   .getResultList();                          // 1 requête
            Map<Long, Long> resultat = new HashMap<>();
            for (Livre livre : livres) {
                long nb = livre.getEmprunts().stream()                         // + 1 requête par livre
                        .filter(e -> e.getDateRetourEffective() == null)
                        .count();
                resultat.put(livre.getId(), nb);
            }
            return resultat;
        }
    }

    /**
     * VERSION CORRIGÉE : UNE SEULE requête, c'est la base qui compte (LEFT JOIN + GROUP BY).
     * LEFT JOIN : les livres sans emprunt en cours apparaissent aussi (avec 0).
     */
    public Map<Long, Long> compterEmpruntsEnCours() {
        try (EntityManager em = JpaUtil.newEntityManager()) {
            List<Object[]> lignes = em.createQuery("""
                    SELECT l.id, COUNT(e)
                    FROM Livre l
                    LEFT JOIN l.emprunts e ON e.dateRetourEffective IS NULL
                    GROUP BY l.id
                    """, Object[].class)
                                      .getResultList();
            Map<Long, Long> resultat = new HashMap<>();
            for (Object[] ligne : lignes) {
                resultat.put((Long) ligne[0], (Long) ligne[1]);
            }
            return resultat;
        }
    }

    // ===================== TP3 : pagination =====================

    /**
     * Une "page" de livres : page 0 = les 'size' premiers, page 1 = les suivants...
     * setFirstResult / setMaxResults deviennent "OFFSET ... LIMIT ..." en SQL.
     */
    public List<Livre> findAll(int page, int size) {
        try (EntityManager em = JpaUtil.newEntityManager()) {
            return em.createQuery("SELECT l FROM Livre l ORDER BY l.titre, l.id", Livre.class)
                     .setFirstResult(page * size)
                     .setMaxResults(size)
                     .getResultList();
        }
    }

    /** Recherche paginée par mot-clé (titre ou auteur). */
    public List<Livre> rechercher(String motCle, int page, int size) {
        try (EntityManager em = JpaUtil.newEntityManager()) {
            return em.createQuery("""
                    SELECT l FROM Livre l
                    WHERE LOWER(l.titre)  LIKE LOWER(CONCAT('%', :q, '%'))
                       OR LOWER(l.auteur) LIKE LOWER(CONCAT('%', :q, '%'))
                    ORDER BY l.titre, l.id
                    """, Livre.class)
                     .setParameter("q", motCle)
                     .setFirstResult(page * size)
                     .setMaxResults(size)
                     .getResultList();
        }
    }
}