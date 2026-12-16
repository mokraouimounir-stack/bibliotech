package com.bibliotech.api;

import jakarta.ws.rs.ApplicationPath;
import org.glassfish.jersey.jsonb.JsonBindingFeature;
import org.glassfish.jersey.server.ResourceConfig;

/**
 * Point d'entrée de l'API REST : toutes les ressources sont sous /bibliotech/api/...
 * Jersey scanne le package com.bibliotech.api pour trouver les classes @Path.
 */
@ApplicationPath("/api")
public class JerseyConfig extends ResourceConfig {

    public JerseyConfig() {
        packages("com.bibliotech.api");
        register(JsonBindingFeature.class);   // objets Java <-> JSON avec JSON-B (Yasson)
    }
}
