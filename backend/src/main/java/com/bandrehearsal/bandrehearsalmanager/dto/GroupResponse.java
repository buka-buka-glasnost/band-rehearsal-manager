package com.bandrehearsal.bandrehearsalmanager.dto;

import com.bandrehearsal.bandrehearsalmanager.models.GroupType;
import com.bandrehearsal.bandrehearsalmanager.models.Member;
import com.bandrehearsal.bandrehearsalmanager.models.MemberRole;
import com.bandrehearsal.bandrehearsalmanager.models.MusicGroup;

/** A group as seen by one of its members. */
public record GroupResponse(Long id, String name, GroupType type, String genre, Integer foundedYear,
                            MemberRole myRole, Long myMemberId) {

    public static GroupResponse of(Member me) {
        MusicGroup group = me.getGroup();
        return new GroupResponse(group.getId(), group.getName(), group.getType(), group.getGenre(),
                group.getFoundedYear(), me.getRole(), me.getId());
    }
}
