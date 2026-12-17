package com.bibliotech.api;

import com.bibliotech.service.EmpruntService;
import com.bibliotech.service.LivreService;
import jakarta.inject.Singleton;
import jakarta.ws.rs.ApplicationPath;
import org.glassfish.jersey.internal.inject.AbstractBinder;
import org.glassfish.jersey.jsonb.JsonBindingFeature;
import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.server.filter.RolesAllowedDynamicFeature;

/**
 * Point d'entrée de l'API REST : toutes les ressources sont sous /bibliotech/api/...
 * Jersey scanne le package com.bibliotech.api pour trouver les classes @Path et @Provider.
 */
@ApplicationPath("/api")
public class JerseyConfig extends ResourceConfig {

    public JerseyConfig() {
        packages("com.bibliotech.api");
        register(JsonBindingFeature.class);          // objets Java <-> JSON avec JSON-B (Yasson)
        register(RolesAllowedDynamicFeature.class);  // exercice 5 : active @RolesAllowed (-> 403)

        // Injection de dépendances (HK2) : explique à Jersey comment fournir les services
        // demandés par "@Inject LivreService service;" dans les ressources.
        register(new AbstractBinder() {
            @Override
            protected void configure() {
                bindAsContract(LivreService.class).in(Singleton.class);
                bindAsContract(EmpruntService.class).in(Singleton.class);
            }
        });
    }
}