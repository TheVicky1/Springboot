package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

/**
 * Partial update payload for {@code PATCH /api/profiles/{id}}.
 * Null fields are ignored and preserve the existing stored values.
 */
public record OrganizerProfilePatchRequest(
        String name,

        @Email(message = "Contact email must be valid")
        String email,

        String mission,

        List<@NotBlank(message = "Cause tags must not be blank") String> causes
) {
}
