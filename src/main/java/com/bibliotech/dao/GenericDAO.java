package com.bibliotech.dao;

import java.util.List;
import java.util.Optional;

/**
 * Contrat commun à tous les DAO.
 * T  = le type de l'objet (Livre, Emprunt...)
 * ID = le type de son identifiant (Long)
 */
public interface GenericDAO<T, ID> {

    List<T>     findAll();              // tous les éléments
    Optional<T> findById(ID id);        // un élément (ou rien s'il n'existe pas)
    void        save(T entity);         // ajouter
    void        update(ID id, T entity);// modifier
    void        delete(ID id);          // supprimer
}