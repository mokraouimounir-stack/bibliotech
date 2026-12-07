package com.bibliotech.model;

import java.util.Map;

/** IllegalArgumentException qui indique, pour chaque champ, le message d'erreur. */
public class ValidationException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;
    private final transient Map<String, String> erreurs;

    public ValidationException(Map<String, String> erreurs) {
        super(String.join(" ", erreurs.values()));
        this.erreurs = erreurs;
    }

    public Map<String, String> getErreurs() {
        return erreurs;
    }
}