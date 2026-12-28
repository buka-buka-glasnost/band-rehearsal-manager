package com.bandrehearsal.bandrehearsalmanager.services;

import com.bandrehearsal.bandrehearsalmanager.dto.MemberRequest;
import com.bandrehearsal.bandrehearsalmanager.dto.MemberResponse;
import com.bandrehearsal.bandrehearsalmanager.exceptions.ConflictException;
import com.bandrehearsal.bandrehearsalmanager.exceptions.ResourceNotFoundException;
import com.bandrehearsal.bandrehearsalmanager.models.Member;
import com.bandrehearsal.bandrehearsalmanager.models.MemberRole;
import com.bandrehearsal.bandrehearsalmanager.repositories.IGroupAttendanceRepository;
import com.bandrehearsal.bandrehearsalmanager.repositories.IGroupInviteRepository;
import com.bandrehearsal.bandrehearsalmanager.repositories.IMemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.bandrehearsal.bandrehearsalmanager.services.ServiceSupport.trimToNull;

@Service
public class MemberService implements IMemberService {

    private final GroupAccess access;
    private final IMemberRepository memberRepository;
    private final IGroupAttendanceRepository attendanceRepository;
    private final IGroupInviteRepository inviteRepository;

    public MemberService(GroupAccess access,
                         IMemberRepository memberRepository,
                         IGroupAttendanceRepository attendanceRepository,
                         IGroupInviteRepository inviteRepository) {
        this.access = access;
        this.memberRepository = memberRepository;
        this.attendanceRepository = attendanceRepository;
        this.inviteRepository = inviteRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MemberResponse> findAll(Long groupId, String username) {
        access.requireMember(groupId, username);
        return memberRepository.findAllInGroup(groupId).stream().map(MemberResponse::of).toList();
    }

    /** Adds someone who has no account yet; they can claim the name later through the invite link. */
    @Override
    @Transactional
    public MemberResponse create(Long groupId, MemberRequest request, String username) {
        Member member = new Member();
        member.setGroup(access.requireLeader(groupId, username).getGroup());
        member.setName(request.name().trim());
        member.setInstrument(trimToNull(request.instrument()));
        member.setRole(MemberRole.MEMBER);
        member.setActive(true);
        return MemberResponse.of(memberRepository.save(member));
    }

    @Override
    @Transactional
    public MemberResponse update(Long groupId, Long memberId, MemberRequest request, String username) {
        Member member = findAsLeader(groupId, memberId, username);
        member.setName(request.name().trim());
        member.setInstrument(trimToNull(request.instrument()));
        return MemberResponse.of(member);
    }

    @Override
    @Transactional
    public MemberResponse changeRole(Long groupId, Long memberId, MemberRole role, String username) {
        Member member = findAsLeader(groupId, memberId, username);
        if (role == MemberRole.LEADER && member.getUser() == null) {
            throw new ConflictException("'" + member.getName() + "' has no account yet, so they cannot lead the group");
        }
        if (role == MemberRole.MEMBER) {
            requireAnotherLeader(member);
        }
        member.setRole(role);
        return MemberResponse.of(member);
    }

    /** Detaches the account, for example when someone claimed the wrong name. */
    @Override
    @Transactional
    public MemberResponse unlink(Long groupId, Long memberId, String username) {
        Member member = findAsLeader(groupId, memberId, username);
        requireAnotherLeader(member);
        detachAccount(member);
        return MemberResponse.of(member);
    }

    @Override
    @Transactional
    public MemberResponse restore(Long groupId, Long memberId, String username) {
        Member member = findAsLeader(groupId, memberId, username);
        member.setActive(true);
        return MemberResponse.of(member);
    }

    /** Also turns off the invite link, or the removed person could walk straight back in with it. */
    @Override
    @Transactional
    public void remove(Long groupId, Long memberId, String username) {
        Member member = findAsLeader(groupId, memberId, username);
        if (member.getUser() != null) {
            // Before the member rows are locked: joining locks the invite first too, so the two cannot deadlock
            inviteRepository.revoke(groupId);
        }
        takeOut(member);
    }

    @Override
    @Transactional
    public void leave(Long groupId, String username) {
        takeOut(access.requireMember(groupId, username));
    }

    private Member findAsLeader(Long groupId, Long memberId, String username) {
        access.requireLeader(groupId, username);
        return memberRepository.findByIdAndGroup_Id(memberId, groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Member with id " + memberId + " not found"));
    }

    /** Members with attendance stay as former members, so the group's history survives. */
    private void takeOut(Member member) {
        requireAnotherLeader(member);
        if (attendanceRepository.existsByMember_Id(member.getId())) {
            detachAccount(member);
            member.setActive(false);
        } else {
            memberRepository.delete(member);
        }
    }

    private static void detachAccount(Member member) {
        member.setUser(null);
        member.setRole(MemberRole.MEMBER);
    }

    /** Call before a member stops being a leader. */
    private void requireAnotherLeader(Member member) {
        if (memberRepository.lockLeaderIds(member.getGroup().getId()).equals(List.of(member.getId()))) {
            throw new ConflictException("A group needs at least one leader");
        }
    }
}
