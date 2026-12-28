package com.bandrehearsal.bandrehearsalmanager.services;

import com.bandrehearsal.bandrehearsalmanager.dto.AttendanceRequest;
import com.bandrehearsal.bandrehearsalmanager.dto.AttendanceResponse;
import com.bandrehearsal.bandrehearsalmanager.exceptions.BadRequestException;
import com.bandrehearsal.bandrehearsalmanager.exceptions.ConflictException;
import com.bandrehearsal.bandrehearsalmanager.exceptions.ResourceNotFoundException;
import com.bandrehearsal.bandrehearsalmanager.models.GroupAttendance;
import com.bandrehearsal.bandrehearsalmanager.models.GroupRehearsal;
import com.bandrehearsal.bandrehearsalmanager.models.Member;
import com.bandrehearsal.bandrehearsalmanager.repositories.IGroupAttendanceRepository;
import com.bandrehearsal.bandrehearsalmanager.repositories.IGroupRehearsalRepository;
import com.bandrehearsal.bandrehearsalmanager.repositories.IMemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class GroupAttendanceService implements IGroupAttendanceService {

    private final GroupAccess access;
    private final IGroupAttendanceRepository attendanceRepository;
    private final IGroupRehearsalRepository rehearsalRepository;
    private final IMemberRepository memberRepository;

    public GroupAttendanceService(GroupAccess access,
                                  IGroupAttendanceRepository attendanceRepository,
                                  IGroupRehearsalRepository rehearsalRepository,
                                  IMemberRepository memberRepository) {
        this.access = access;
        this.attendanceRepository = attendanceRepository;
        this.rehearsalRepository = rehearsalRepository;
        this.memberRepository = memberRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceResponse> findAll(Long groupId, String username) {
        access.requireMember(groupId, username);
        return attendanceRepository.findAllInGroup(groupId).stream().map(AttendanceResponse::of).toList();
    }

    @Override
    @Transactional
    public AttendanceResponse create(Long groupId, AttendanceRequest request, String username) {
        access.requireLeader(groupId, username);
        Member member = findMember(groupId, request);
        GroupRehearsal rehearsal = findRehearsal(groupId, request);
        if (!member.isActive()) {
            throw new BadRequestException("'" + member.getName() + "' is no longer in the group");
        }
        if (attendanceRepository.existsByMember_IdAndRehearsal_Id(member.getId(), rehearsal.getId())) {
            throw duplicate(member);
        }
        return AttendanceResponse.of(attendanceRepository.save(apply(new GroupAttendance(), member, rehearsal, request)));
    }

    @Override
    @Transactional
    public AttendanceResponse update(Long groupId, Long id, AttendanceRequest request, String username) {
        GroupAttendance attendance = findAsLeader(groupId, id, username);
        Member member = findMember(groupId, request);
        GroupRehearsal rehearsal = findRehearsal(groupId, request);
        // A former member's own records can still be corrected
        if (!member.isActive() && !member.getId().equals(attendance.getMember().getId())) {
            throw new BadRequestException("'" + member.getName() + "' is no longer in the group");
        }
        if (attendanceRepository.existsByMember_IdAndRehearsal_IdAndIdNot(member.getId(), rehearsal.getId(), id)) {
            throw duplicate(member);
        }
        return AttendanceResponse.of(apply(attendance, member, rehearsal, request));
    }

    @Override
    @Transactional
    public void delete(Long groupId, Long id, String username) {
        attendanceRepository.delete(findAsLeader(groupId, id, username));
    }

    private GroupAttendance findAsLeader(Long groupId, Long id, String username) {
        access.requireLeader(groupId, username);
        return attendanceRepository.findByIdAndRehearsal_Group_Id(id, groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance with id " + id + " not found"));
    }

    private Member findMember(Long groupId, AttendanceRequest request) {
        return memberRepository.findByIdAndGroup_Id(request.memberId(), groupId)
                .orElseThrow(() -> new BadRequestException("Member with id " + request.memberId() + " does not exist"));
    }

    private GroupRehearsal findRehearsal(Long groupId, AttendanceRequest request) {
        return rehearsalRepository.findByIdAndGroup_Id(request.rehearsalId(), groupId)
                .orElseThrow(() -> new BadRequestException("Rehearsal with id " + request.rehearsalId() + " does not exist"));
    }

    private static GroupAttendance apply(GroupAttendance attendance, Member member, GroupRehearsal rehearsal,
                                         AttendanceRequest request) {
        attendance.setMember(member);
        attendance.setRehearsal(rehearsal);
        attendance.setPresent(request.present());
        return attendance;
    }

    private static ConflictException duplicate(Member member) {
        return new ConflictException("Attendance for '" + member.getName() + "' at this rehearsal already exists");
    }
}
