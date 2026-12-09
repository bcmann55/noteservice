package com.example.note;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request body for creating or updating a note. The team is deliberately not part of the request; it comes from the
 * JWT.
 *
 * @param title   required, non-blank, max 200 characters
 * @param content optional, max 10000 characters
 */
public record NoteRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 10000) String content) {
}
