package com.bandrehearsal.bandrehearsalmanager.services;

import com.bandrehearsal.bandrehearsalmanager.dto.CreateGroupRequest;
import com.bandrehearsal.bandrehearsalmanager.dto.GroupResponse;
import com.bandrehearsal.bandrehearsalmanager.dto.UpdateGroupRequest;
import com.bandrehearsal.bandrehearsalmanager.exceptions.ConflictException;
import com.bandrehearsal.bandrehearsalmanager.models.Member;
import com.bandrehearsal.bandrehearsalmanager.models.MemberRole;
import com.bandrehearsal.bandrehearsalmanager.models.MusicGroup;
import com.bandrehearsal.bandrehearsalmanager.repositories.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.bandrehearsal.bandrehearsalmanager.services.ServiceSupport.trimToNull;

@Service
public class GroupService implements IGroupService {

    private final GroupAccess access;
    private final IMusicGroupRepository groupRepository;
    private final IMemberRepository memberRepository;
    private final IGroupRoomRepository roomRepository;
    private final IGroupRehearsalRepository rehearsalRepository;
    private final IGroupInviteRepository inviteRepository;
    private final IAppUserRepository userRepository;

    public GroupService(GroupAccess access,
                        IMusicGroupRepository groupRepository,
                        IMemberRepository memberRepository,
                        IGroupRoomRepository roomRepository,
                        IGroupRehearsalRepository rehearsalRepository,
                        IGroupInviteRepository inviteRepository,
                        IAppUserRepository userRepository) {
        this.access = access;
        this.groupRepository = groupRepository;
        this.memberRepository = memberRepository;
        this.roomRepository = roomRepository;
        this.rehearsalRepository = rehearsalRepository;
        this.inviteRepository = inviteRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<GroupResponse> findMine(String username) {
        return memberRepository.findAllActive(username).stream().map(GroupResponse::of).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public GroupResponse findById(Long groupId, String username) {
        return GroupResponse.of(access.requireMember(groupId, username));
    }

    /** Anyone with an account can create a group and becomes its first leader. */
    @Override
    @Transactional
    public GroupResponse create(CreateGroupRequest request, String username) {
        MusicGroup group = new MusicGroup();
        group.setName(request.name().trim());
        group.setType(request.type());
        group.setGenre(trimToNull(request.genre()));
        group.setFoundedYear(request.foundedYear());
        groupRepository.save(group);

        Member leader = new Member();
        leader.setGroup(group);
        leader.setUser(userRepository.findByUsername(username).orElseThrow());
        leader.setName(request.myName().trim());
        leader.setRole(MemberRole.LEADER);
        leader.setActive(true);
        return GroupResponse.of(memberRepository.save(leader));
    }

    @Override
    @Transactional
    public GroupResponse update(Long groupId, UpdateGroupRequest request, String username) {
        Member me = access.requireLeader(groupId, username);
        MusicGroup group = me.getGroup();
        group.setName(request.name().trim());
        group.setType(request.type());
        group.setGenre(trimToNull(request.genre()));
        group.setFoundedYear(request.foundedYear());
        return GroupResponse.of(me);
    }

    @Override
    @Transactional
    public void delete(Long groupId, String username) {
        MusicGroup group = access.requireLeader(groupId, username).getGroup();
        if (rehearsalRepository.existsByGroup_Id(groupId)) {
            throw new ConflictException("Group '" + group.getName() + "' has rehearsals; delete them first");
        }
        inviteRepository.deleteById(groupId);
        roomRepository.deleteAllByGroup_Id(groupId);
        memberRepository.deleteAllByGroup_Id(groupId);
        groupRepository.delete(group);
    }
}
