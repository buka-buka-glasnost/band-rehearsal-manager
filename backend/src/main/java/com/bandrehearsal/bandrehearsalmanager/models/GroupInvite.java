package com.bandrehearsal.bandrehearsalmanager.models;

import jakarta.persistence.*;

import java.time.Instant;

/** The one active invite link of a group. Readable on purpose, so the leader can copy it again. */
@Entity
@Table(name = "group_invites")
public class GroupInvite {

    @Id
    @Column(name = "group_id")
    private Long groupId;

    @Column(nullable = false, unique = true, length = 64)
    private String token;

    @Column(nullable = false)
    private Instant expiresAt;

    public Long getGroupId() { return groupId; }
    public void setGroupId(Long groupId) { this.groupId = groupId; }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
}
