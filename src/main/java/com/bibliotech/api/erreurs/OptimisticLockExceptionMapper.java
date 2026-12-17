package com.bibliotech.api.erreurs;

import jakarta.persistence.OptimisticLockException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/** Deux modifications simultanées de la même ligne (@Version, exercice 6) -> 409. */
@Provider
public class OptimisticLockExceptionMapper implements ExceptionMapper<OptimisticLockException> {

    @Override
    public Response toResponse(OptimisticLockException ex) {
        return ErreurJson.reponse(Response.Status.CONFLICT,
                "La ressource a été modifiée en même temps par quelqu'un d'autre. Réessayez.");
    }
}