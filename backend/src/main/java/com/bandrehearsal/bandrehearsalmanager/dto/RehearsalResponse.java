package com.bandrehearsal.bandrehearsalmanager.dto;

import com.bandrehearsal.bandrehearsalmanager.models.GroupRehearsal;

import java.time.LocalDate;

/** @param room null only for old records that never had one */
public record RehearsalResponse(Long id, LocalDate date, Integer durationMinutes,
                                Long groupId, String groupName, RoomResponse room) {

    public static RehearsalResponse of(GroupRehearsal rehearsal) {
        return new RehearsalResponse(rehearsal.getId(), rehearsal.getDate(), rehearsal.getDurationMinutes(),
                rehearsal.getGroup().getId(), rehearsal.getGroup().getName(),
                rehearsal.getRoom() == null ? null : RoomResponse.of(rehearsal.getRoom()));
    }
}
