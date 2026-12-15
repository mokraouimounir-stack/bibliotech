package com.bibliotech.service;

/** Levée quand on veut emprunter un livre qui n'a plus aucun exemplaire disponible. */
public class LivreIndisponibleException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public LivreIndisponibleException(long livreId) {
        super("Plus aucun exemplaire disponible pour le livre n°" + livreId);
    }
}