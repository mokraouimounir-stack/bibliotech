package com.bibliotech.api.erreurs;

import jakarta.json.bind.JsonbException;
import jakarta.persistence.OptimisticLockException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

import static net.logstash.logback.argument.StructuredArguments.kv;

/**
 * Filet de sécurité : TOUTE exception non prévue -> 500 en JSON.
 * - la stack trace est écrite dans les logs du SERVEUR (jamais envoyée au client) ;
 * - le client reçoit un identifiant d'erreur pour la retrouver dans les logs (champ "idErreur").
 * Cas particuliers détectés dans la chaîne des causes :
 * - JSON mal formé (JsonbException)                 -> 400
 * - OptimisticLockException emballée par le commit  -> 409
 */
@Provider
public class ErreurInterneMapper implements ExceptionMapper<Throwable> {

    private static final Logger LOG = LoggerFactory.getLogger(ErreurInterneMapper.class);

    @Override
    public Response toResponse(Throwable ex) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof JsonbException) {
                return ErreurJson.reponse(Response.Status.BAD_REQUEST, "Corps JSON invalide ou mal formé.");
            }
            if (cause instanceof OptimisticLockException) {
                return ErreurJson.reponse(Response.Status.CONFLICT,
                        "La ressource a été modifiée en même temps par quelqu'un d'autre. Réessayez.");
            }
        }

        String idErreur = UUID.randomUUID().toString();
        // le dernier argument (ex) est une exception : Logback ajoute la stack trace dans le champ "stack_trace"
        LOG.error("Erreur interne {}", kv("idErreur", idErreur), ex);
        return ErreurJson.reponse(Response.Status.INTERNAL_SERVER_ERROR,
                "Erreur interne. Référence : " + idErreur);
    }
}