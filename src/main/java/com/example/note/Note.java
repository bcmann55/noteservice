package com.example.note;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * JPA entity for a note. Every note belongs to exactly one team, identified by {@link #teamId}; all queries must
 * be scoped by it (see {@link NoteRepository}).
 */
@Entity
@Table(name = "note", indexes = @Index(name = "idx_note_team", columnList = "teamId"))
public class Note {

    /** Database-generated identifier. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    /** Owning team, taken from the JWT {@code team} claim; never from client input. */
    @Column(nullable = false, length = 100)
    public String teamId;

    /** Short title (required, max 200 characters). */
    @Column(nullable = false, length = 200)
    public String title;

    /** Optional body text (max 10000 characters). */
    @Column(length = 10000)
    public String content;

    /** Name of the user (from the token) who created the note. */
    @Column(nullable = false, length = 100)
    public String createdBy;

    /** Creation timestamp (UTC). */
    @Column(nullable = false)
    public Instant createdAt;

    /** Timestamp of the last modification (UTC). */
    @Column(nullable = false)
    public Instant updatedAt;
}
