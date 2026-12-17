package com.bibliotech.api;

import com.bibliotech.api.dto.LivreCreateDTO;
import com.bibliotech.api.dto.LivreReadDTO;
import com.bibliotech.api.dto.LivreUpdateDTO;
import com.bibliotech.model.Livre;
import com.bibliotech.service.LivreService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.core.UriInfo;

import java.net.URI;
import java.util.List;

/**
 * Ressource REST du catalogue : /api/livres
 * Aucune logique métier ici : on traduit HTTP <-> DTO et on délègue au LivreService.
 * Sécurité en 2 couches (defense in depth) :
 *  1. @RolesAllowed("ADMIN") : refus dès la couche REST (403) ;
 *  2. le service revérifie le rôle (estAdmin) avant toute écriture.
 */
@Path("/livres")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class LivreResource {

    @Inject
    LivreService service;

    @Context
    SecurityContext sec;

    /** GET /api/livres?q=...&page=0&size=20 -> 200 + liste (tout utilisateur connecté) */
    @GET
    public List<LivreReadDTO> list(@DefaultValue("")   @QueryParam("q")    String q,
                                   @DefaultValue("0")  @QueryParam("page") int page,
                                   @DefaultValue("20") @QueryParam("size") int size) {
        List<Livre> livres = q.isBlank()
                ? service.lister(page, size)
                : service.rechercher(q.trim(), page, size);
        return livres.stream().map(LivreReadDTO::from).toList();
    }

    /** GET /api/livres/{id} -> 200, ou 404 si inconnu */
    @GET
    @Path("/{id}")
    public LivreReadDTO get(@PathParam("id") long id) {
        return LivreReadDTO.from(service.chercher(id)
                .orElseThrow(() -> new NotFoundException("livre id=" + id)));
    }

    /** POST /api/livres -> 201 Created + header Location vers le nouveau livre */
    @POST
    @RolesAllowed("ADMIN")
    public Response create(@Valid LivreCreateDTO dto, @Context UriInfo uri) {
        Livre livre = service.creer(dto.toEntity(), estAdmin());
        URI location = uri.getAbsolutePathBuilder()
                          .path(String.valueOf(livre.getId()))
                          .build();
        return Response.created(location)
                       .entity(LivreReadDTO.from(livre))
                       .build();
    }

    /** PUT /api/livres/{id} -> 200 + livre modifié (mise à jour INTÉGRALE) */
    @PUT
    @Path("/{id}")
    @RolesAllowed("ADMIN")
    public LivreReadDTO update(@PathParam("id") long id, @Valid LivreUpdateDTO dto) {
        return LivreReadDTO.from(service.modifier(id,
                dto.titre(), dto.auteur(), dto.anneePublication(),
                dto.exemplairesTotal(), dto.exemplairesDisponibles(), estAdmin()));
    }

    /** DELETE /api/livres/{id} -> 204 No Content */
    @DELETE
    @Path("/{id}")
    @RolesAllowed("ADMIN")
    public Response delete(@PathParam("id") long id) {
        service.supprimer(id, estAdmin());
        return Response.noContent().build();
    }

    private boolean estAdmin() {
        return sec != null && sec.isUserInRole("ADMIN");
    }
}