package com.bandrehearsal.bandrehearsalmanager.services;

import com.bandrehearsal.bandrehearsalmanager.exceptions.ForbiddenException;
import com.bandrehearsal.bandrehearsalmanager.exceptions.ResourceNotFoundException;
import com.bandrehearsal.bandrehearsalmanager.models.Member;
import com.bandrehearsal.bandrehearsalmanager.models.MemberRole;
import com.bandrehearsal.bandrehearsalmanager.repositories.IMemberRepository;
import org.springframework.stereotype.Component;

/**
 * The one place that decides who may see or change a group. Every service method that takes a group id
 * calls it first. Rights come from the database on each request, so a change applies immediately.
 */
@Component
public class GroupAccess {

    private final IMemberRepository memberRepository;

    public GroupAccess(IMemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    /** Outsiders get the same 404 as for a group that does not exist, so ids reveal nothing. */
    public Member requireMember(Long groupId, String username) {
        return memberRepository.findActive(groupId, username)
                .orElseThrow(() -> new ResourceNotFoundException("Group with id " + groupId + " not found"));
    }

    public Member requireLeader(Long groupId, String username) {
        Member member = requireMember(groupId, username);
        if (member.getRole() != MemberRole.LEADER) {
            throw new ForbiddenException("Only a leader of the group can do this");
        }
        return member;
    }
}
