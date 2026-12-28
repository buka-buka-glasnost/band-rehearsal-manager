package com.bandrehearsal.bandrehearsalmanager.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record RehearsalRequest(
        @NotNull(message = "Date is required") LocalDate date,
        @NotNull(message = "Duration is required")
        @Min(value = 15, message = "Duration must be at least 15 minutes")
        @Max(value = 720, message = "Duration must be at most 720 minutes")
        Integer durationMinutes,
        @NotNull(message = "Room is required") Long roomId) {
}
