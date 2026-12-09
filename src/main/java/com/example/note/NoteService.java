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

@RequestScoped
public class NoteService {

    static final String TEAM_CLAIM = "team";
    static final Pattern TEAM_PATTERN = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    private static final Logger AUDIT = Logger.getLogger("audit");

    @Inject
    JsonWebToken jwt;

    @Inject
    NoteRepository repository;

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

    String currentUser() {
        String name = jwt.getName();
        return name == null || name.isBlank() ? jwt.getSubject() : name;
    }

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

    public List<Note> list() {
        return repository.listByTeam(currentTeam());
    }

    public Note get(Long id) {
        String team = currentTeam();
        return repository.findByIdAndTeam(id, team).orElseThrow(() -> {
            AUDIT.warnf("DENIED reason=not-found-in-team team=%s user=%s note=%d", team, currentUser(), id);
            return new NotFoundException();
        });
    }

    @Transactional
    public Note update(Long id, String title, String content) {
        Note note = get(id);
        note.title = title;
        note.content = content;
        note.updatedAt = Instant.now();
        AUDIT.infof("UPDATE team=%s user=%s note=%d", note.teamId, currentUser(), id);
        return note;
    }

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
