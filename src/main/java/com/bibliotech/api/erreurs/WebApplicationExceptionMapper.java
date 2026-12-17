package com.bibliotech.api.erreurs;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/**
 * Toutes les exceptions HTTP de JAX-RS (NotFoundException -> 404, ForbiddenException -> 403,
 * NotAllowedException -> 405...) : on garde leur code, mais on répond en JSON.
 */
@Provider
public class WebApplicationExceptionMapper implements ExceptionMapper<WebApplicationException> {

    @Override
    public Response toResponse(WebApplicationException ex) {
        Response.StatusType statut = ex.getResponse().getStatusInfo();
        return ErreurJson.reponse(statut.getStatusCode(), statut.getReasonPhrase(), ex.getMessage(), null);
    }
}