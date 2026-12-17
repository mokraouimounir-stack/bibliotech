package com.bibliotech.persistence;

import com.bibliotech.model.Emprunt;
import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.Optional;

public class EmpruntRepository implements JpaRepository<Emprunt, Long> {

    @Override
    public List<Emprunt> findAll() {
        try (EntityManager em = JpaUtil.newEntityManager()) {
            return em.createQuery("""
                    SELECT e FROM Emprunt e
                    JOIN FETCH e.livre
                    JOIN FETCH e.etudiant
                    ORDER BY e.dateEmprunt DESC
                    """, Emprunt.class)
                     .getResultList();
        }
    }

    @Override
    public Optional<Emprunt> findById(Long id) {
        try (EntityManager em = JpaUtil.newEntityManager()) {
            return em.createQuery("""
                    SELECT e FROM Emprunt e
                    JOIN FETCH e.livre
                    JOIN FETCH e.etudiant
                    WHERE e.id = :id
                    """, Emprunt.class)
                     .setParameter("id", id)
                     .getResultStream()
                     .findFirst();
        }
    }

    @Override
    public Emprunt save(Emprunt emprunt) {
        return Tx.inTransaction(em -> {
            if (emprunt.getId() == null) {
                em.persist(emprunt);
                return emprunt;
            }
            return em.merge(emprunt);
        });
    }

    @Override
    public void deleteById(Long id) {
        Tx.inTransaction(em -> {
            Emprunt emprunt = em.find(Emprunt.class, id);
            if (emprunt != null) {
                em.remove(emprunt);
            }
        });
    }

    /** Emprunts non rendus (en cours ou en retard). */
    public List<Emprunt> findNonRendus() {
        try (EntityManager em = JpaUtil.newEntityManager()) {
            return em.createQuery("""
                    SELECT e FROM Emprunt e
                    JOIN FETCH e.livre
                    JOIN FETCH e.etudiant
                    WHERE e.dateRetourEffective IS NULL
                    ORDER BY e.dateRetourPrevue
                    """, Emprunt.class)
                     .getResultList();
        }
    }

    /** Emprunts non rendus d'un étudiant (TP JPA). */
    public List<Emprunt> findEnCoursPourEtudiant(Long etudiantId) {
        try (EntityManager em = JpaUtil.newEntityManager()) {
            return em.createQuery("""
                    SELECT e FROM Emprunt e
                    JOIN FETCH e.livre
                    JOIN FETCH e.etudiant
                    WHERE e.etudiant.id = :etudiantId
                      AND e.dateRetourEffective IS NULL
                    ORDER BY e.dateRetourPrevue
                    """, Emprunt.class)
                     .setParameter("etudiantId", etudiantId)
                     .getResultList();
        }
    }

    /** TP3 : TOUS les emprunts d'un étudiant (en cours + rendus) -> GET /api/emprunts pour un USER. */
    public List<Emprunt> findByEtudiant(Long etudiantId) {
        try (EntityManager em = JpaUtil.newEntityManager()) {
            return em.createQuery("""
                    SELECT e FROM Emprunt e
                    JOIN FETCH e.livre
                    JOIN FETCH e.etudiant
                    WHERE e.etudiant.id = :etudiantId
                    ORDER BY e.dateEmprunt DESC
                    """, Emprunt.class)
                     .setParameter("etudiantId", etudiantId)
                     .getResultList();
        }
    }

    /** Emprunts en retard : date prévue dépassée et pas encore rendus. */
    public List<Emprunt> findEnRetard() {
        try (EntityManager em = JpaUtil.newEntityManager()) {
            return em.createQuery("""
                    SELECT e FROM Emprunt e
                    JOIN FETCH e.livre
                    JOIN FETCH e.etudiant
                    WHERE e.dateRetourPrevue < CURRENT_DATE
                      AND e.dateRetourEffective IS NULL
                    """, Emprunt.class)
                     .getResultList();
        }
    }
}