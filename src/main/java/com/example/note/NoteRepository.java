package com.example.note;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;
import java.util.Optional;

/**
 * Panache repository for {@link Note}. Every method filters by team so that one team can never reach another
 * team's data.
 */
@ApplicationScoped
public class NoteRepository implements PanacheRepository<Note> {

    /**
     * Finds a note by id within a team.
     *
     * @param id     note id
     * @param teamId owning team
     * @return the note, or empty if it does not exist or belongs to another team
     */
    public Optional<Note> findByIdAndTeam(Long id, String teamId) {
        return find("id = ?1 and teamId = ?2", id, teamId).firstResultOptional();
    }

    /**
     * Lists all notes of a team, most recently updated first.
     *
     * @param teamId owning team
     * @return the team's notes (possibly empty)
     */
    public List<Note> listByTeam(String teamId) {
        return list("teamId = ?1 order by updatedAt desc", teamId);
    }

    /**
     * Deletes a note by id within a team.
     *
     * @param id     note id
     * @param teamId owning team
     * @return {@code true} if a note was deleted, {@code false} if none matched in that team
     */
    public boolean deleteByIdAndTeam(Long id, String teamId) {
        return delete("id = ?1 and teamId = ?2", id, teamId) > 0;
    }
}
