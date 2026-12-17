package com.bibliotech.api;

import com.bibliotech.api.dto.EmpruntCreateDTO;
import com.bibliotech.api.dto.EmpruntReadDTO;
import com.bibliotech.security.UserPrincipal;
import com.bibliotech.service.EmpruntService;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.core.UriInfo;

import java.net.URI;
import java.util.List;

/**
 * Ressource REST des emprunts : /api/emprunts
 * Aucune règle "qui a le droit" ici : on transmet l'utilisateur connecté au service,
 * qui applique les règles (exercice 6). La ressource ne fait que traduire HTTP <-> DTO.
 */
@Path("/emprunts")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class EmpruntResource {

    @Inject
    EmpruntService service;

    @Context
    SecurityContext sec;

    /** GET /api/emprunts -> 200 : mes emprunts (USER) / tous (ADMIN) */
    @GET
    public List<EmpruntReadDTO> list() {
        return service.listerVisibles(courant(), estAdmin()).stream()
                      .map(EmpruntReadDTO::from).toList();
    }

    /** GET /api/emprunts/{id} -> 200, 404 si inconnu, 403 si emprunt d'un autre étudiant */
    @GET
    @Path("/{id}")
    public EmpruntReadDTO get(@PathParam("id") long id) {
        return EmpruntReadDTO.from(service.chercherVisible(id, courant(), estAdmin()));
    }

    /** POST /api/emprunts -> 201 Created + Location (403 si un USER emprunte pour un autre) */
    @POST
    public Response create(@Valid EmpruntCreateDTO dto, @Context UriInfo uri) {
        Long id = service.enregistrerEmprunt(dto.livreId(), dto.etudiantId(), dto.dureeJours(),
                                             courant(), estAdmin());
        URI location = uri.getAbsolutePathBuilder().path(String.valueOf(id)).build();
        return Response.created(location).build();
    }

    /** POST /api/emprunts/{id}/retour -> 200 (403 si emprunt d'un autre, 409 si déjà rendu) */
    @POST
    @Path("/{id}/retour")
    public EmpruntReadDTO retour(@PathParam("id") long id) {
        return EmpruntReadDTO.from(service.enregistrerRetour(id, courant(), estAdmin()));
    }

    /** L'utilisateur connecté, installé par JaasAuthFilter. */
    private UserPrincipal courant() {
        return (UserPrincipal) sec.getUserPrincipal();
    }

    private boolean estAdmin() {
        return sec.isUserInRole("ADMIN");
    }
}