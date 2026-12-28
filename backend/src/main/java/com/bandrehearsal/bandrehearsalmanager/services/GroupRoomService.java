package com.bandrehearsal.bandrehearsalmanager.services;

import com.bandrehearsal.bandrehearsalmanager.dto.RoomRequest;
import com.bandrehearsal.bandrehearsalmanager.dto.RoomResponse;
import com.bandrehearsal.bandrehearsalmanager.exceptions.ConflictException;
import com.bandrehearsal.bandrehearsalmanager.exceptions.ResourceNotFoundException;
import com.bandrehearsal.bandrehearsalmanager.models.GroupRoom;
import com.bandrehearsal.bandrehearsalmanager.repositories.IGroupRehearsalRepository;
import com.bandrehearsal.bandrehearsalmanager.repositories.IGroupRoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class GroupRoomService implements IGroupRoomService {

    private final GroupAccess access;
    private final IGroupRoomRepository roomRepository;
    private final IGroupRehearsalRepository rehearsalRepository;

    public GroupRoomService(GroupAccess access,
                            IGroupRoomRepository roomRepository,
                            IGroupRehearsalRepository rehearsalRepository) {
        this.access = access;
        this.roomRepository = roomRepository;
        this.rehearsalRepository = rehearsalRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoomResponse> findAll(Long groupId, String username) {
        access.requireMember(groupId, username);
        return roomRepository.findAllByGroup_IdOrderByNameAscIdAsc(groupId).stream().map(RoomResponse::of).toList();
    }

    @Override
    @Transactional
    public RoomResponse create(Long groupId, RoomRequest request, String username) {
        GroupRoom room = new GroupRoom();
        room.setGroup(access.requireLeader(groupId, username).getGroup());
        return RoomResponse.of(roomRepository.save(apply(request, room)));
    }

    @Override
    @Transactional
    public RoomResponse update(Long groupId, Long id, RoomRequest request, String username) {
        return RoomResponse.of(apply(request, findAsLeader(groupId, id, username)));
    }

    @Override
    @Transactional
    public void delete(Long groupId, Long id, String username) {
        GroupRoom room = findAsLeader(groupId, id, username);
        if (rehearsalRepository.existsByRoom_Id(id)) {
            throw new ConflictException("Room '" + room.getName() + "' has rehearsals; delete them first");
        }
        roomRepository.delete(room);
    }

    private GroupRoom findAsLeader(Long groupId, Long id, String username) {
        access.requireLeader(groupId, username);
        return roomRepository.findByIdAndGroup_Id(id, groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Room with id " + id + " not found"));
    }

    private static GroupRoom apply(RoomRequest request, GroupRoom room) {
        room.setName(request.name().trim());
        room.setAddress(request.address().trim());
        room.setCapacity(request.capacity());
        return room;
    }
}
