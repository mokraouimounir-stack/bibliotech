package com.bibliotech.api;

import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import java.util.Map;

/** Démonstration des paramètres : ?q=...&limit=... et /{id} */
@Path("/params")
@Produces(MediaType.APPLICATION_JSON)
public class ParamsResource {

    // GET /api/params/query?q=java&limit=5
    @GET
    @Path("/query")
    public Map<String, Object> query(@DefaultValue("") @QueryParam("q") String q,
                                     @DefaultValue("10") @QueryParam("limit") int limit) {
        // @DefaultValue("") sur q : Map.of refuse les null (sinon erreur 500 si q est absent)
        return Map.of("q", q, "limit", limit);
    }

    // GET /api/params/path/42
    @GET
    @Path("/path/{id}")
    public Map<String, Object> path(@PathParam("id") long id) {
        return Map.of("id", id);
    }
}