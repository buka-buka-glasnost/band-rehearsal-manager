package com.bandrehearsal.bandrehearsalmanager.services;

import com.bandrehearsal.bandrehearsalmanager.dto.RehearsalRequest;
import com.bandrehearsal.bandrehearsalmanager.dto.RehearsalResponse;
import com.bandrehearsal.bandrehearsalmanager.exceptions.BadRequestException;
import com.bandrehearsal.bandrehearsalmanager.exceptions.ConflictException;
import com.bandrehearsal.bandrehearsalmanager.exceptions.ResourceNotFoundException;
import com.bandrehearsal.bandrehearsalmanager.models.GroupRehearsal;
import com.bandrehearsal.bandrehearsalmanager.repositories.IGroupAttendanceRepository;
import com.bandrehearsal.bandrehearsalmanager.repositories.IGroupRehearsalRepository;
import com.bandrehearsal.bandrehearsalmanager.repositories.IGroupRoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class GroupRehearsalService implements IGroupRehearsalService {

    private final GroupAccess access;
    private final IGroupRehearsalRepository rehearsalRepository;
    private final IGroupRoomRepository roomRepository;
    private final IGroupAttendanceRepository attendanceRepository;

    public GroupRehearsalService(GroupAccess access,
                                 IGroupRehearsalRepository rehearsalRepository,
                                 IGroupRoomRepository roomRepository,
                                 IGroupAttendanceRepository attendanceRepository) {
        this.access = access;
        this.rehearsalRepository = rehearsalRepository;
        this.roomRepository = roomRepository;
        this.attendanceRepository = attendanceRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RehearsalResponse> findAll(Long groupId, String username) {
        access.requireMember(groupId, username);
        return rehearsalRepository.findAllInGroup(groupId).stream().map(RehearsalResponse::of).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RehearsalResponse> findUpcoming(String username, LocalDate from) {
        return rehearsalRepository.findUpcoming(username, from).stream().map(RehearsalResponse::of).toList();
    }

    @Override
    @Transactional
    public RehearsalResponse create(Long groupId, RehearsalRequest request, String username) {
        GroupRehearsal rehearsal = new GroupRehearsal();
        rehearsal.setGroup(access.requireLeader(groupId, username).getGroup());
        return RehearsalResponse.of(rehearsalRepository.save(apply(groupId, request, rehearsal)));
    }

    @Override
    @Transactional
    public RehearsalResponse update(Long groupId, Long id, RehearsalRequest request, String username) {
        return RehearsalResponse.of(apply(groupId, request, findAsLeader(groupId, id, username)));
    }

    @Override
    @Transactional
    public void delete(Long groupId, Long id, String username) {
        GroupRehearsal rehearsal = findAsLeader(groupId, id, username);
        if (attendanceRepository.existsByRehearsal_Id(id)) {
            throw new ConflictException("Rehearsal on " + rehearsal.getDate() + " has attendance records; delete them first");
        }
        rehearsalRepository.delete(rehearsal);
    }

    private GroupRehearsal findAsLeader(Long groupId, Long id, String username) {
        access.requireLeader(groupId, username);
        return rehearsalRepository.findByIdAndGroup_Id(id, groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Rehearsal with id " + id + " not found"));
    }

    /** The room must belong to the same group. */
    private GroupRehearsal apply(Long groupId, RehearsalRequest request, GroupRehearsal rehearsal) {
        rehearsal.setRoom(roomRepository.findByIdAndGroup_Id(request.roomId(), groupId)
                .orElseThrow(() -> new BadRequestException("Room with id " + request.roomId() + " does not exist")));
        rehearsal.setDate(request.date());
        rehearsal.setDurationMinutes(request.durationMinutes());
        return rehearsal;
    }
}
