package com.example.note;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.jboss.logging.Logger;

import java.util.Map;

/**
 * Makes sure unexpected errors never leak stack traces, SQL or internal details to clients.
 */
@Provider
public class GlobalExceptionMapper implements ExceptionMapper<Throwable> {

    private static final Logger LOG = Logger.getLogger(GlobalExceptionMapper.class);

    /**
     * Maps an exception to a safe response: JAX-RS exceptions keep their own response, JSON parse errors become 400,
     * and everything else becomes a generic 500 (details are only logged).
     *
     * @param exception the thrown exception
     * @return the response sent to the client
     */
    @Override
    public Response toResponse(Throwable exception) {
        if (exception instanceof WebApplicationException web) {
            return web.getResponse();
        }
        if (isJsonError(exception)) {
            return error(Response.Status.BAD_REQUEST, "Malformed request body");
        }
        LOG.error("Unhandled exception", exception);
        return error(Response.Status.INTERNAL_SERVER_ERROR, "Internal server error");
    }

    /** Returns {@code true} if the exception or any cause comes from the Jackson JSON library. */
    private static boolean isJsonError(Throwable exception) {
        for (Throwable t = exception; t != null; t = t.getCause()) {
            String name = t.getClass().getName();
            if (name.startsWith("com.fasterxml.jackson.") || name.startsWith("tools.jackson.")) {
                return true;
            }
        }
        return false;
    }

    /** Builds a JSON body of the form {@code {"error": message}}. */
    private static Response error(Response.Status status, String message) {
        return Response.status(status).type(MediaType.APPLICATION_JSON)
                .entity(Map.of("error", message)).build();
    }
}
