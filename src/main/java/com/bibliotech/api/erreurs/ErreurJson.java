package com.bibliotech.api.erreurs;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fabrique les réponses d'erreur de l'API, TOUTES au même format JSON :
 * { "status": 404, "error": "Not Found", "message": "...", "violations": [...], "timestamp": "..." }
 * Utilisée par tous les ExceptionMapper du package.
 */
public final class ErreurJson {

    private ErreurJson() {
    }

    /** Erreur simple : un code HTTP + un message. */
    public static Response reponse(Response.Status status, String message) {
        return reponse(status.getStatusCode(), status.getReasonPhrase(), message, null);
    }

    /** Erreur complète (violations = liste des champs invalides, ou null). */
    public static Response reponse(int status, String error, String message,
                                   List<Map<String, String>> violations) {
        Map<String, Object> corps = new LinkedHashMap<>();     // LinkedHashMap : garde l'ordre des champs
        corps.put("status", status);
        corps.put("error", error);
        if (message != null) {
            corps.put("message", message);
        }
        if (violations != null) {
            corps.put("violations", violations);
        }
        corps.put("timestamp", Instant.now().toString());

        return Response.status(status)
                       .type(MediaType.APPLICATION_JSON_TYPE)
                       .entity(corps)
                       .build();
    }

    /** Une violation : { "field": "titre", "error": "ne doit pas être vide" } */
    public static Map<String, String> violation(String champ, String erreur) {
        Map<String, String> v = new LinkedHashMap<>();
        v.put("field", champ);
        v.put("error", erreur);
        return v;
    }
}