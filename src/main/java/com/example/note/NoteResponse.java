package com.example.note;

import java.time.Instant;

/**
 * Note representation returned to clients. The owning team is intentionally not exposed.
 *
 * @param id        note id
 * @param title     note title
 * @param content   note body, may be {@code null}
 * @param createdBy user who created the note
 * @param createdAt creation time (UTC)
 * @param updatedAt last modification time (UTC)
 */
public record NoteResponse(
        Long id,
        String title,
        String content,
        String createdBy,
        Instant createdAt,
        Instant updatedAt) {

    /**
     * Maps an entity to its response form.
     *
     * @param n the note entity
     * @return the response DTO
     */
    static NoteResponse from(Note n) {
        return new NoteResponse(n.id, n.title, n.content, n.createdBy, n.createdAt, n.updatedAt);
    }
}
