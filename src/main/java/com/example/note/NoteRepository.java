package com.example.note;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class NoteRepository implements PanacheRepository<Note> {

    public Optional<Note> findByIdAndTeam(Long id, String teamId) {
        return find("id = ?1 and teamId = ?2", id, teamId).firstResultOptional();
    }

    public List<Note> listByTeam(String teamId) {
        return list("teamId = ?1 order by updatedAt desc", teamId);
    }

    public boolean deleteByIdAndTeam(Long id, String teamId) {
        return delete("id = ?1 and teamId = ?2", id, teamId) > 0;
    }
}
