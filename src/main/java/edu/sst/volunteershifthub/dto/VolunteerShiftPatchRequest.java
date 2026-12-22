package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

/**
 * Partial update payload for {@code PATCH /api/listings/{id}}.
 * Null fields are ignored and preserve the existing stored values.
 */
public record VolunteerShiftPatchRequest(
        String title,
        String description,
        List<@NotBlank(message = "Cause tags must not be blank") String> tags,
        Long ownerId
) {
}
