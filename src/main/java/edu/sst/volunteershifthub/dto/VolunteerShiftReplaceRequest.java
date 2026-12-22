package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record VolunteerShiftReplaceRequest(
        @NotBlank(message = "Shift title is required")
        String title,

        @NotBlank(message = "Shift description is required")
        String description,

        @NotEmpty(message = "At least one cause tag is required")
        List<@NotBlank(message = "Cause tags must not be blank") String> tags,

        @NotNull(message = "Owner ID is required")
        Long ownerId
) {
}
