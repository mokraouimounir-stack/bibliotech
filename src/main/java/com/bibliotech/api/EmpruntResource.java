package com.bibliotech.api;

import com.bibliotech.api.dto.EmpruntCreateDTO;
import com.bibliotech.api.dto.EmpruntReadDTO;
import com.bibliotech.service.EmpruntService;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

import java.net.URI;
import java.util.List;

/**
 * Ressource REST des emprunts : /api/emprunts
 * Version SANS sécurité (exercice 2). Les contrôles "USER = seulement ses emprunts"
 * seront ajoutés à l'exercice 5, quand on connaîtra l'utilisateur connecté.
 */
@Path("/emprunts")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class EmpruntResource {

    @Inject
    EmpruntService service;

    /** GET /api/emprunts -> 200 + tous les emprunts */
    @GET
    public List<EmpruntReadDTO> list() {
        return service.listerTous().stream().map(EmpruntReadDTO::from).toList();
    }

    /** GET /api/emprunts/{id} -> 200, ou 404 */
    @GET
    @Path("/{id}")
    public EmpruntReadDTO get(@PathParam("id") long id) {
        return EmpruntReadDTO.from(service.chercher(id)
                .orElseThrow(() -> new NotFoundException("emprunt id=" + id)));
    }

    /** POST /api/emprunts -> 201 Created + Location vers le nouvel emprunt */
    @POST
    public Response create(@Valid EmpruntCreateDTO dto, @Context UriInfo uri) {
        Long id = service.enregistrerEmprunt(dto.livreId(), dto.etudiantId(), dto.dureeJours());
        URI location = uri.getAbsolutePathBuilder().path(String.valueOf(id)).build();
        return Response.created(location).build();
    }

    /** POST /api/emprunts/{id}/retour -> 200 + emprunt mis à jour (statut RENDU) */
    @POST
    @Path("/{id}/retour")
    public EmpruntReadDTO retour(@PathParam("id") long id) {
        return EmpruntReadDTO.from(service.enregistrerRetour(id));
    }
}