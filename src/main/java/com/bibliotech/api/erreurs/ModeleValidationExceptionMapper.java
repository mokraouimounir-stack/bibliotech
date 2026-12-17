package com.bibliotech.api.erreurs;

import com.bibliotech.model.ValidationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import java.util.List;
import java.util.Map;

/** Validation faite dans le service (LivreService.valider) -> 400, même format que Bean Validation. */
@Provider
public class ModeleValidationExceptionMapper implements ExceptionMapper<ValidationException> {

    @Override
    public Response toResponse(ValidationException ex) {
        List<Map<String, String>> violations = ex.getErreurs().entrySet().stream()
                .map(e -> ErreurJson.violation(e.getKey(), e.getValue()))
                .toList();
        return ErreurJson.reponse(400, "Bad Request", null, violations);
    }
}