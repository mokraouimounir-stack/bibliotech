package com.bibliotech.api.erreurs;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/** Paramètre incohérent détecté par le service (ex. : durée négative) -> 400. */
@Provider
public class IllegalArgumentExceptionMapper implements ExceptionMapper<IllegalArgumentException> {

    @Override
    public Response toResponse(IllegalArgumentException ex) {
        return ErreurJson.reponse(Response.Status.BAD_REQUEST, ex.getMessage());
    }
}