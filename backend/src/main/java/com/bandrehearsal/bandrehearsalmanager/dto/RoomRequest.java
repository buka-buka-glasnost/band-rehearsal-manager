package com.bandrehearsal.bandrehearsalmanager.dto;

import jakarta.validation.constraints.*;

public record RoomRequest(
        @NotBlank(message = "Name is required") @Size(max = 255) String name,
        @NotBlank(message = "Address is required") @Size(max = 255) String address,
        @NotNull(message = "Capacity is required")
        @Min(value = 1, message = "Capacity must be at least 1")
        @Max(value = 100, message = "Capacity must be at most 100")
        Integer capacity) {
}
