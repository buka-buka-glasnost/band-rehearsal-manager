package com.bandrehearsal.bandrehearsalmanager.dto;

import com.bandrehearsal.bandrehearsalmanager.models.GroupAttendance;

public record AttendanceResponse(Long id, RehearsalResponse rehearsal, Long memberId, String memberName, Boolean present) {

    public static AttendanceResponse of(GroupAttendance attendance) {
        return new AttendanceResponse(attendance.getId(), RehearsalResponse.of(attendance.getRehearsal()),
                attendance.getMember().getId(), attendance.getMember().getName(), attendance.isPresent());
    }
}
