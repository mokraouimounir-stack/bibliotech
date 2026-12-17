package com.bibliotech.api.erreurs;

import com.bibliotech.service.LivreIndisponibleException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/** Plus aucun exemplaire disponible : conflit avec l'état actuel de la ressource -> 409. */
@Provider
public class LivreIndisponibleExceptionMapper implements ExceptionMapper<LivreIndisponibleException> {

    @Override
    public Response toResponse(LivreIndisponibleException ex) {
        return ErreurJson.reponse(Response.Status.CONFLICT, ex.getMessage());
    }
}