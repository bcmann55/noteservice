package com.example.note;

import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.net.URI;
import java.util.List;

/**
 * REST API for notes at {@code /notes}. Requires a JWT with the {@code user} group; all operations are limited to the
 * team in the token's {@code team} claim (enforced in {@link NoteService}). Notes of other teams yield 404.
 */
@Path("/notes")
@RolesAllowed("user")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class NoteResource {

    @Inject
    NoteService service;

    /**
     * Creates a note for the caller's team.
     *
     * @param request validated note data
     * @return 201 with the created note and a {@code Location} header
     */
    @POST
    public Response create(@Valid NoteRequest request) {
        NoteResponse created = NoteResponse.from(service.create(request.title(), request.content()));
        return Response.created(URI.create("/notes/" + created.id())).entity(created).build();
    }

    /**
     * Lists the caller's team notes, most recently updated first.
     *
     * @return the notes (possibly empty)
     */
    @GET
    public List<NoteResponse> list() {
        return service.list().stream().map(NoteResponse::from).toList();
    }

    /**
     * Gets one note.
     *
     * @param id note id
     * @return the note; 404 if missing or owned by another team
     */
    @GET
    @Path("/{id}")
    public NoteResponse get(@PathParam("id") Long id) {
        return NoteResponse.from(service.get(id));
    }

    /**
     * Updates the title and content of a note.
     *
     * @param id      note id
     * @param request validated new data
     * @return the updated note; 404 if missing or owned by another team
     */
    @PUT
    @Path("/{id}")
    public NoteResponse update(@PathParam("id") Long id, @Valid NoteRequest request) {
        return NoteResponse.from(service.update(id, request.title(), request.content()));
    }

    /**
     * Deletes a note.
     *
     * @param id note id
     * @return 204; 404 if missing or owned by another team
     */
    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id) {
        service.delete(id);
        return Response.noContent().build();
    }
}
