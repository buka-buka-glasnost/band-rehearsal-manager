package com.bandrehearsal.bandrehearsalmanager.controllers;

import com.bandrehearsal.bandrehearsalmanager.dto.AttendanceRequest;
import com.bandrehearsal.bandrehearsalmanager.dto.AttendanceResponse;
import com.bandrehearsal.bandrehearsalmanager.services.IGroupAttendanceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/groups/{groupId}/attendances")
public class GroupAttendanceController {

    private final IGroupAttendanceService attendanceService;

    public GroupAttendanceController(IGroupAttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @GetMapping
    public List<AttendanceResponse> getList(@PathVariable Long groupId, Principal user) {
        return attendanceService.findAll(groupId, user.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AttendanceResponse create(@PathVariable Long groupId, @Valid @RequestBody AttendanceRequest request, Principal user) {
        return attendanceService.create(groupId, request, user.getName());
    }

    @PutMapping("/{id}")
    public AttendanceResponse update(@PathVariable Long groupId, @PathVariable Long id,
                              @Valid @RequestBody AttendanceRequest request, Principal user) {
        return attendanceService.update(groupId, id, request, user.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long groupId, @PathVariable Long id, Principal user) {
        attendanceService.delete(groupId, id, user.getName());
    }
}
