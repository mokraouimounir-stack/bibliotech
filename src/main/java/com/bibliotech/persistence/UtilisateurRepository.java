package com.bibliotech.persistence;

import com.bibliotech.model.Utilisateur;
import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.Optional;

/** Accès aux comptes de connexion. LEFT JOIN FETCH etudiant : l'étudiant peut être null (admin). */
public class UtilisateurRepository implements JpaRepository<Utilisateur, Long> {

    /** Utilisé par DbLoginModule : retrouve un compte à partir du login saisi. */
    public Optional<Utilisateur> findByLogin(String login) {
        try (EntityManager em = JpaUtil.newEntityManager()) {
            return em.createQuery("""
                    SELECT u FROM Utilisateur u
                    LEFT JOIN FETCH u.etudiant
                    WHERE u.login = :login
                    """, Utilisateur.class)
                     .setParameter("login", login)
                     .getResultStream()
                     .findFirst();
        }
    }

    /** Utilisé par TokenLoginModule : recharge le compte à partir de l'id stocké avec le token. */
    @Override
    public Optional<Utilisateur> findById(Long id) {
        try (EntityManager em = JpaUtil.newEntityManager()) {
            return em.createQuery("""
                    SELECT u FROM Utilisateur u
                    LEFT JOIN FETCH u.etudiant
                    WHERE u.id = :id
                    """, Utilisateur.class)
                     .setParameter("id", id)
                     .getResultStream()
                     .findFirst();
        }
    }

    @Override
    public List<Utilisateur> findAll() {
        try (EntityManager em = JpaUtil.newEntityManager()) {
            return em.createQuery("SELECT u FROM Utilisateur u LEFT JOIN FETCH u.etudiant ORDER BY u.login",
                                  Utilisateur.class)
                     .getResultList();
        }
    }

    @Override
    public Utilisateur save(Utilisateur utilisateur) {
        return Tx.inTransaction(em -> {
            if (utilisateur.getId() == null) {
                em.persist(utilisateur);
                return utilisateur;
            }
            return em.merge(utilisateur);
        });
    }

    @Override
    public void deleteById(Long id) {
        Tx.inTransaction(em -> {
            Utilisateur u = em.find(Utilisateur.class, id);
            if (u != null) {
                em.remove(u);
            }
        });
    }
}
