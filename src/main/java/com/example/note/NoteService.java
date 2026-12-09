package com.example.note;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;
import org.eclipse.microprofile.jwt.JsonWebToken;
import org.jboss.logging.Logger;

import java.time.Instant;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Business logic for notes. Resolves the caller's team from the JWT and scopes every operation to it, so callers
 * can only see or change their own team's notes. Create, update, delete and denied accesses are written to the
 * {@code audit} log (never token contents).
 */
@RequestScoped
public class NoteService {

    /** Name of the JWT claim holding the team. */
    static final String TEAM_CLAIM = "team";

    /** Allowed team format; anything else is rejected with 403. */
    static final Pattern TEAM_PATTERN = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    private static final Logger AUDIT = Logger.getLogger("audit");

    @Inject
    JsonWebToken jwt;

    @Inject
    NoteRepository repository;

    /**
     * Returns the caller's team from the token.
     *
     * @return the validated team id
     * @throws ForbiddenException if the claim is missing, blank or malformed
     */
    String currentTeam() {
        Object claim = jwt.getClaim(TEAM_CLAIM);
        if (claim == null || claim.toString().isBlank()) {
            AUDIT.warnf("DENIED reason=missing-team user=%s", currentUser());
            throw new ForbiddenException("Token has no team claim");
        }
        String team = claim.toString();
        if (!TEAM_PATTERN.matcher(team).matches()) {
            AUDIT.warnf("DENIED reason=invalid-team user=%s", currentUser());
            throw new ForbiddenException("Token has an invalid team claim");
        }
        return team;
    }

    /**
     * Returns the caller's name (token name, falling back to the subject).
     *
     * @return the user name, possibly {@code null}
     */
    String currentUser() {
        String name = jwt.getName();
        return name == null || name.isBlank() ? jwt.getSubject() : name;
    }

    /**
     * Creates a note owned by the caller's team.
     *
     * @param title   note title
     * @param content note body, may be {@code null}
     * @return the persisted note
     */
    @Transactional
    public Note create(String title, String content) {
        Note note = new Note();
        note.teamId = currentTeam();
        note.createdBy = currentUser() == null ? "unknown" : currentUser();
        note.title = title;
        note.content = content;
        note.createdAt = Instant.now();
        note.updatedAt = note.createdAt;
        repository.persist(note);
        AUDIT.infof("CREATE team=%s user=%s note=%d", note.teamId, note.createdBy, note.id);
        return note;
    }

    /**
     * Lists the caller's team notes.
     *
     * @return the notes, most recently updated first
     */
    public List<Note> list() {
        return repository.listByTeam(currentTeam());
    }

    /**
     * Gets a note of the caller's team.
     *
     * @param id note id
     * @return the note
     * @throws NotFoundException if it does not exist in the caller's team (no distinction from other teams)
     */
    public Note get(Long id) {
        String team = currentTeam();
        return repository.findByIdAndTeam(id, team).orElseThrow(() -> {
            AUDIT.warnf("DENIED reason=not-found-in-team team=%s user=%s note=%d", team, currentUser(), id);
            return new NotFoundException();
        });
    }

    /**
     * Updates a note of the caller's team.
     *
     * @param id      note id
     * @param title   new title
     * @param content new body, may be {@code null}
     * @return the updated note
     * @throws NotFoundException if it does not exist in the caller's team
     */
    @Transactional
    public Note update(Long id, String title, String content) {
        Note note = get(id);
        note.title = title;
        note.content = content;
        note.updatedAt = Instant.now();
        AUDIT.infof("UPDATE team=%s user=%s note=%d", note.teamId, currentUser(), id);
        return note;
    }

    /**
     * Deletes a note of the caller's team.
     *
     * @param id note id
     * @throws NotFoundException if it does not exist in the caller's team
     */
    @Transactional
    public void delete(Long id) {
        String team = currentTeam();
        if (!repository.deleteByIdAndTeam(id, team)) {
            AUDIT.warnf("DENIED reason=not-found-in-team team=%s user=%s note=%d", team, currentUser(), id);
            throw new NotFoundException();
        }
        AUDIT.infof("DELETE team=%s user=%s note=%d", team, currentUser(), id);
    }
}
