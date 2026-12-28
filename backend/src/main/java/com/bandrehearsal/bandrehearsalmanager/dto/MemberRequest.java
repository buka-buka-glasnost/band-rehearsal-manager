package com.bandrehearsal.bandrehearsalmanager.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MemberRequest(
        @NotBlank(message = "Name is required") @Size(max = 255) String name,
        @Size(max = 255) String instrument) {
}
