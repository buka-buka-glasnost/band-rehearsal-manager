package com.bandrehearsal.bandrehearsalmanager.services;

import com.bandrehearsal.bandrehearsalmanager.dto.MemberRequest;
import com.bandrehearsal.bandrehearsalmanager.dto.MemberResponse;
import com.bandrehearsal.bandrehearsalmanager.models.MemberRole;

import java.util.List;

public interface IMemberService {
    List<MemberResponse> findAll(Long groupId, String username);
    MemberResponse create(Long groupId, MemberRequest request, String username);
    MemberResponse update(Long groupId, Long memberId, MemberRequest request, String username);
    MemberResponse changeRole(Long groupId, Long memberId, MemberRole role, String username);
    MemberResponse unlink(Long groupId, Long memberId, String username);
    MemberResponse restore(Long groupId, Long memberId, String username);
    void remove(Long groupId, Long memberId, String username);
    void leave(Long groupId, String username);
}
