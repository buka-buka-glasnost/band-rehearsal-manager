package com.bandrehearsal.bandrehearsalmanager.dto;

import com.bandrehearsal.bandrehearsalmanager.models.MemberRole;
import jakarta.validation.constraints.NotNull;

public record MemberRoleRequest(@NotNull(message = "Role is required") MemberRole role) {
}
