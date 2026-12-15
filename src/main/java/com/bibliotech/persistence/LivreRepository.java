package com.bibliotech.persistence;

import com.bibliotech.model.Livre;
import jakarta.persistence.EntityManager;

import java.util.List;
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
}