package com.example.note;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;
import org.eclipse.microprofile.jwt.JsonWebToken;

import java.time.Instant;
import java.util.List;

@RequestScoped
public class NoteService {

    static final String TEAM_CLAIM = "team";

    @Inject
    JsonWebToken jwt;

    @Inject
    NoteRepository repository;

    String currentTeam() {
        Object claim = jwt.getClaim(TEAM_CLAIM);
        if (claim == null || claim.toString().isBlank()) {
            throw new ForbiddenException("Token has no team claim");
        }
        return claim.toString();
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
        return note;
    }

    public List<Note> list() {
        return repository.listByTeam(currentTeam());
    }

    public Note get(Long id) {
        return repository.findByIdAndTeam(id, currentTeam()).orElseThrow(NotFoundException::new);
    }

    @Transactional
    public Note update(Long id, String title, String content) {
        Note note = get(id);
        note.title = title;
        note.content = content;
        note.updatedAt = Instant.now();
        return note;
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.deleteByIdAndTeam(id, currentTeam())) {
            throw new NotFoundException();
        }
    }
}
