package com.bibliotech.api;

import com.bibliotech.service.EmpruntService;
import com.bibliotech.service.LivreService;
import io.swagger.v3.jaxrs2.integration.resources.OpenApiResource;
import io.swagger.v3.oas.integration.SwaggerConfiguration;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import jakarta.inject.Singleton;
import jakarta.ws.rs.ApplicationPath;
import org.glassfish.jersey.internal.inject.AbstractBinder;
import org.glassfish.jersey.jsonb.JsonBindingFeature;
import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.server.filter.RolesAllowedDynamicFeature;

import java.util.Set;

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
        register(documentationOpenApi());            // exercice 9 : GET /api/openapi.json et /api/openapi.yaml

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

    /**
     * Exercice 9 : documentation OpenAPI 3 générée AUTOMATIQUEMENT à partir des annotations
     * JAX-RS (@Path, @GET, @POST, @PathParam, @QueryParam...) et des DTO.
     * Elle déclare aussi le schéma de sécurité "Bearer" pour que les outils (Swagger UI, Postman)
     * sachent qu'il faut envoyer "Authorization: Bearer <token>".
     */
    private static OpenApiResource documentationOpenApi() {
        OpenAPI description = new OpenAPI()
                .info(new Info()
                        .title("BiblioTech API")
                        .version("1.0")
                        .description("API REST de la bibliothèque : catalogue, emprunts, authentification par token "
                                   + "(POST /api/login, puis header Authorization: Bearer <token>)."))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));

        SwaggerConfiguration config = new SwaggerConfiguration()
                .openAPI(description)
                .resourcePackages(Set.of("com.bibliotech.api"))
                .prettyPrint(true);

        OpenApiResource ressource = new OpenApiResource();
        ressource.setOpenApiConfiguration(config);
        return ressource;
    }
}