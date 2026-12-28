package com.bandrehearsal.bandrehearsalmanager.dto;

import com.bandrehearsal.bandrehearsalmanager.models.GroupInvite;

import java.time.Instant;

public record InviteResponse(String token, Instant expiresAt) {

    public static InviteResponse of(GroupInvite invite) {
        return new InviteResponse(invite.getToken(), invite.getExpiresAt());
    }
}
