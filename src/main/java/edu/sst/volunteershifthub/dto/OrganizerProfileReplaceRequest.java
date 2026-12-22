package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record OrganizerProfileReplaceRequest(
        @NotBlank(message = "Organization name is required")
        String name,

        @NotBlank(message = "Contact email is required")
        @Email(message = "Contact email must be valid")
        String email,

        @NotBlank(message = "Mission is required")
        String mission,

        @NotEmpty(message = "At least one cause tag is required")
        List<@NotBlank(message = "Cause tags must not be blank") String> causes
) {
}
