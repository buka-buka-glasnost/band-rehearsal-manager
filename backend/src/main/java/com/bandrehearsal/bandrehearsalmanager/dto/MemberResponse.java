package com.bandrehearsal.bandrehearsalmanager.dto;

import com.bandrehearsal.bandrehearsalmanager.models.Member;
import com.bandrehearsal.bandrehearsalmanager.models.MemberRole;

/** @param hasAccount whether someone has signed up and claimed this member */
public record MemberResponse(Long id, String name, String instrument, MemberRole role,
                             boolean hasAccount, boolean active) {

    public static MemberResponse of(Member member) {
        return new MemberResponse(member.getId(), member.getName(), member.getInstrument(), member.getRole(),
                member.getUser() != null, member.isActive());
    }
}
