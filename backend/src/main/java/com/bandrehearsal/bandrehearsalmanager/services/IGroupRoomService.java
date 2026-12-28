package com.bandrehearsal.bandrehearsalmanager.services;

import com.bandrehearsal.bandrehearsalmanager.dto.RoomRequest;
import com.bandrehearsal.bandrehearsalmanager.dto.RoomResponse;

import java.util.List;

public interface IGroupRoomService {
    List<RoomResponse> findAll(Long groupId, String username);
    RoomResponse create(Long groupId, RoomRequest request, String username);
    RoomResponse update(Long groupId, Long id, RoomRequest request, String username);
    void delete(Long groupId, Long id, String username);
}
