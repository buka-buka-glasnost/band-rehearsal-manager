package com.bandrehearsal.bandrehearsalmanager.dto;

import jakarta.validation.constraints.Size;

/** Either memberId, to claim a name already on the list, or name, to join as someone new. */
public record JoinRequest(Long memberId, @Size(max = 255) String name, @Size(max = 255) String instrument) {
}
