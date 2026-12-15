package com.bibliotech.persistence;

import java.util.List;
import java.util.Optional;

/** Contrat commun à tous les repositories (ancien GenericDAO du TP précédent). */
public interface JpaRepository<T, ID> {

    List<T> findAll();

    Optional<T> findById(ID id);

    T save(T entity);          // INSERT si l'id est null, UPDATE sinon

    void deleteById(ID id);
}