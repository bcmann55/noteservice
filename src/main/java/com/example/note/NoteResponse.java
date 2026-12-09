package com.example.note;

import java.time.Instant;

public record NoteResponse(
        Long id,
        String title,
        String content,
        String createdBy,
        Instant createdAt,
        Instant updatedAt) {

    static NoteResponse from(Note n) {
        return new NoteResponse(n.id, n.title, n.content, n.createdBy, n.createdAt, n.updatedAt);
    }
}
