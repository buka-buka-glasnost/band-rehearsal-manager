package com.bandrehearsal.bandrehearsalmanager.dto;

import com.bandrehearsal.bandrehearsalmanager.models.GroupRoom;

public record RoomResponse(Long id, String name, String address, Integer capacity) {

    public static RoomResponse of(GroupRoom room) {
        return new RoomResponse(room.getId(), room.getName(), room.getAddress(), room.getCapacity());
    }
}
