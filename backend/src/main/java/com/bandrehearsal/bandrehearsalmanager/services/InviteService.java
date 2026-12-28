package com.bandrehearsal.bandrehearsalmanager.services;

import com.bandrehearsal.bandrehearsalmanager.dto.GroupResponse;
import com.bandrehearsal.bandrehearsalmanager.dto.InvitePreview;
import com.bandrehearsal.bandrehearsalmanager.dto.InviteResponse;
import com.bandrehearsal.bandrehearsalmanager.dto.JoinRequest;
import com.bandrehearsal.bandrehearsalmanager.exceptions.BadRequestException;
import com.bandrehearsal.bandrehearsalmanager.exceptions.ConflictException;
import com.bandrehearsal.bandrehearsalmanager.exceptions.ResourceNotFoundException;
import com.bandrehearsal.bandrehearsalmanager.models.AppUser;
import com.bandrehearsal.bandrehearsalmanager.models.GroupInvite;
import com.bandrehearsal.bandrehearsalmanager.models.Member;
import com.bandrehearsal.bandrehearsalmanager.models.MemberRole;
import com.bandrehearsal.bandrehearsalmanager.models.MusicGroup;
import com.bandrehearsal.bandrehearsalmanager.repositories.IAppUserRepository;
import com.bandrehearsal.bandrehearsalmanager.repositories.IGroupInviteRepository;
import com.bandrehearsal.bandrehearsalmanager.repositories.IMemberRepository;
import com.bandrehearsal.bandrehearsalmanager.repositories.IMusicGroupRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

import static com.bandrehearsal.bandrehearsalmanager.services.ServiceSupport.trimToNull;

@Service
public class InviteService implements IInviteService {

    private static final Duration LIFETIME = Duration.ofDays(7);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final GroupAccess access;
    private final IGroupInviteRepository inviteRepository;
    private final IMusicGroupRepository groupRepository;
    private final IMemberRepository memberRepository;
    private final IAppUserRepository userRepository;

    public InviteService(GroupAccess access,
                         IGroupInviteRepository inviteRepository,
                         IMusicGroupRepository groupRepository,
                         IMemberRepository memberRepository,
                         IAppUserRepository userRepository) {
        this.access = access;
        this.inviteRepository = inviteRepository;
        this.groupRepository = groupRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<InviteResponse> findActive(Long groupId, String username) {
        access.requireLeader(groupId, username);
        return inviteRepository.findById(groupId).filter(InviteService::isActive).map(InviteResponse::of);
    }

    /** Creates a link. A group has one at a time, so the previous link stops working. */
    @Override
    @Transactional
    public InviteResponse replace(Long groupId, String username) {
        access.requireLeader(groupId, username);
        GroupInvite invite = inviteRepository.findById(groupId).orElseGet(GroupInvite::new);
        invite.setGroupId(groupId);
        invite.setToken(newToken());
        invite.setExpiresAt(Instant.now().plus(LIFETIME));
        return InviteResponse.of(inviteRepository.save(invite));
    }

    @Override
    @Transactional
    public void revoke(Long groupId, String username) {
        access.requireLeader(groupId, username);
        inviteRepository.deleteById(groupId);
    }

    @Override
    @Transactional(readOnly = true)
    public InvitePreview preview(String token, String username) {
        MusicGroup group = findGroup(token);
        List<InvitePreview.UnclaimedMember> unclaimed = memberRepository.findAllInGroup(group.getId()).stream()
                .filter(member -> member.isActive() && member.getUser() == null)
                .map(member -> new InvitePreview.UnclaimedMember(member.getId(), member.getName(), member.getInstrument()))
                .toList();
        boolean alreadyMember = memberRepository.findActive(group.getId(), username).isPresent();
        return new InvitePreview(group.getId(), group.getName(), alreadyMember, unclaimed);
    }

    /** Joining again, for example after a double click, just returns the group. */
    @Override
    @Transactional
    public GroupResponse join(String token, JoinRequest request, String username) {
        inviteRepository.lockByToken(token);
        MusicGroup group = findGroup(token);
        return memberRepository.findActive(group.getId(), username)
                .map(GroupResponse::of)
                .orElseGet(() -> addToGroup(group, request, username));
    }

    private GroupResponse addToGroup(MusicGroup group, JoinRequest request, String username) {
        AppUser user = userRepository.findByUsername(username).orElseThrow();
        if (request.memberId() != null) {
            return GroupResponse.of(claim(group, request.memberId(), user));
        }
        String name = trimToNull(request.name());
        if (name == null) {
            throw new BadRequestException("Choose your name from the list or enter a new one");
        }
        Member member = new Member();
        member.setGroup(group);
        member.setUser(user);
        member.setName(name);
        member.setInstrument(trimToNull(request.instrument()));
        member.setRole(MemberRole.MEMBER);
        member.setActive(true);
        return GroupResponse.of(memberRepository.save(member));
    }

    private Member claim(MusicGroup group, Long memberId, AppUser user) {
        Member member = memberRepository.findByIdAndGroup_Id(memberId, group.getId())
                .filter(Member::isActive)
                .orElseThrow(() -> new BadRequestException("Member with id " + memberId + " does not exist"));
        if (member.getUser() != null) {
            throw new ConflictException("Someone has already claimed that name");
        }
        member.setUser(user);
        return member;
    }

    /** Unknown, replaced, revoked and expired links all look the same. */
    private MusicGroup findGroup(String token) {
        return inviteRepository.findByToken(token)
                .filter(InviteService::isActive)
                .flatMap(invite -> groupRepository.findById(invite.getGroupId()))
                .orElseThrow(() -> new ResourceNotFoundException("This invite link is no longer valid"));
    }

    private static boolean isActive(GroupInvite invite) {
        return invite.getExpiresAt().isAfter(Instant.now());
    }

    /** 256 random bits, URL-safe Base64. */
    private static String newToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
