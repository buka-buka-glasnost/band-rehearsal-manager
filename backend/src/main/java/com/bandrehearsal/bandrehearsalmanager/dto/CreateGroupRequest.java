package com.bandrehearsal.bandrehearsalmanager.dto;

import com.bandrehearsal.bandrehearsalmanager.models.GroupType;
import jakarta.validation.constraints.*;

/** @param myName how the creator is listed among the members */
public record CreateGroupRequest(
        @NotBlank(message = "Name is required") @Size(max = 255) String name,
        @NotNull(message = "Type is required") GroupType type,
        @Size(max = 255) String genre,
        @Min(value = 1900, message = "Founded year must be 1900 or later")
        @Max(value = 2100, message = "Founded year must be 2100 or earlier")
        Integer foundedYear,
        @NotBlank(message = "Your name is required") @Size(max = 255) String myName) {
}
