package com.bandrehearsal.bandrehearsalmanager.services;

import com.bandrehearsal.bandrehearsalmanager.dto.AttendanceRequest;
import com.bandrehearsal.bandrehearsalmanager.dto.AttendanceResponse;

import java.util.List;

public interface IGroupAttendanceService {
    List<AttendanceResponse> findAll(Long groupId, String username);
    AttendanceResponse create(Long groupId, AttendanceRequest request, String username);
    AttendanceResponse update(Long groupId, Long id, AttendanceRequest request, String username);
    void delete(Long groupId, Long id, String username);
}
