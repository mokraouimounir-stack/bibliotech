package com.bibliotech.api;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.time.Instant;
import java.util.Map;

/** Premier endpoint de test : GET /api/helloWorld */
@Path("/helloWorld")
@Produces(MediaType.APPLICATION_JSON)
public class HelloResource {

    @GET
    public Map<String, String> hello() {
        return Map.of("message", "Hello REST World !",
                      "timestamp", Instant.now().toString());
    }
}