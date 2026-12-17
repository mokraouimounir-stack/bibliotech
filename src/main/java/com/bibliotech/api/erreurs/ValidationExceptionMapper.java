package com.bibliotech.api.erreurs;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** @Valid a refusé le DTO reçu -> 400 avec la liste des champs invalides. */
@Provider
public class ValidationExceptionMapper implements ExceptionMapper<ConstraintViolationException> {

    @Override
    public Response toResponse(ConstraintViolationException ex) {
        List<Map<String, String>> violations = ex.getConstraintViolations().stream()
                .map(v -> ErreurJson.violation(nomDuChamp(v), v.getMessage()))
                .sorted(Comparator.comparing((Map<String, String> m) -> m.get("field")))
                .toList();
        return ErreurJson.reponse(400, "Bad Request", null, violations);
    }

    /** Le chemin vaut par ex. "create.arg0.titre" : on garde seulement le dernier morceau, "titre". */
    private static String nomDuChamp(ConstraintViolation<?> v) {
        String nom = v.getPropertyPath().toString();
        for (Path.Node noeud : v.getPropertyPath()) {
            nom = noeud.getName();
        }
        return nom;
    }
}