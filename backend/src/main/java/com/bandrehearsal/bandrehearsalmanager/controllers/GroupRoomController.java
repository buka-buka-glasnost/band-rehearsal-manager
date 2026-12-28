package com.bandrehearsal.bandrehearsalmanager.controllers;

import com.bandrehearsal.bandrehearsalmanager.dto.RoomRequest;
import com.bandrehearsal.bandrehearsalmanager.dto.RoomResponse;
import com.bandrehearsal.bandrehearsalmanager.services.IGroupRoomService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/groups/{groupId}/rooms")
public class GroupRoomController {

    private final IGroupRoomService roomService;

    public GroupRoomController(IGroupRoomService roomService) {
        this.roomService = roomService;
    }

    @GetMapping
    public List<RoomResponse> getList(@PathVariable Long groupId, Principal user) {
        return roomService.findAll(groupId, user.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoomResponse create(@PathVariable Long groupId, @Valid @RequestBody RoomRequest request, Principal user) {
        return roomService.create(groupId, request, user.getName());
    }

    @PutMapping("/{id}")
    public RoomResponse update(@PathVariable Long groupId, @PathVariable Long id,
                              @Valid @RequestBody RoomRequest request, Principal user) {
        return roomService.update(groupId, id, request, user.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long groupId, @PathVariable Long id, Principal user) {
        roomService.delete(groupId, id, user.getName());
    }
}
