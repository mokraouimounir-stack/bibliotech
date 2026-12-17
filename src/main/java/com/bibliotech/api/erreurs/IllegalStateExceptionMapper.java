package com.bibliotech.api.erreurs;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/** Opération impossible dans l'état actuel (ex. : emprunt déjà rendu) -> 409. */
@Provider
public class IllegalStateExceptionMapper implements ExceptionMapper<IllegalStateException> {

    @Override
    public Response toResponse(IllegalStateException ex) {
        return ErreurJson.reponse(Response.Status.CONFLICT, ex.getMessage());
    }
}