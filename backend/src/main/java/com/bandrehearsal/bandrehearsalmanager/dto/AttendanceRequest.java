package com.bandrehearsal.bandrehearsalmanager.dto;

import jakarta.validation.constraints.NotNull;

public record AttendanceRequest(
        @NotNull(message = "Rehearsal is required") Long rehearsalId,
        @NotNull(message = "Member is required") Long memberId,
        @NotNull(message = "Present flag is required") Boolean present) {
}
