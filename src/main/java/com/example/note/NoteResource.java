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

@Path("/notes")
@RolesAllowed("user")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class NoteResource {

    @Inject
    NoteService service;

    @POST
    public Response create(@Valid NoteRequest request) {
        NoteResponse created = NoteResponse.from(service.create(request.title(), request.content()));
        return Response.created(URI.create("/notes/" + created.id())).entity(created).build();
    }

    @GET
    public List<NoteResponse> list() {
        return service.list().stream().map(NoteResponse::from).toList();
    }

    @GET
    @Path("/{id}")
    public NoteResponse get(@PathParam("id") Long id) {
        return NoteResponse.from(service.get(id));
    }

    @PUT
    @Path("/{id}")
    public NoteResponse update(@PathParam("id") Long id, @Valid NoteRequest request) {
        return NoteResponse.from(service.update(id, request.title(), request.content()));
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id) {
        service.delete(id);
        return Response.noContent().build();
    }
}
