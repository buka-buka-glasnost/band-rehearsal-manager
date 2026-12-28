package com.bandrehearsal.bandrehearsalmanager.services;

import com.bandrehearsal.bandrehearsalmanager.dto.GroupResponse;
import com.bandrehearsal.bandrehearsalmanager.dto.InvitePreview;
import com.bandrehearsal.bandrehearsalmanager.dto.InviteResponse;
import com.bandrehearsal.bandrehearsalmanager.dto.JoinRequest;

import java.util.Optional;

public interface IInviteService {
    Optional<InviteResponse> findActive(Long groupId, String username);
    InviteResponse replace(Long groupId, String username);
    void revoke(Long groupId, String username);
    InvitePreview preview(String token, String username);
    GroupResponse join(String token, JoinRequest request, String username);
}
