package com.bandrehearsal.bandrehearsalmanager.controllers;

import com.bandrehearsal.bandrehearsalmanager.dto.CreateGroupRequest;
import com.bandrehearsal.bandrehearsalmanager.dto.GroupResponse;
import com.bandrehearsal.bandrehearsalmanager.dto.UpdateGroupRequest;
import com.bandrehearsal.bandrehearsalmanager.services.IGroupService;
import com.bandrehearsal.bandrehearsalmanager.services.IMemberService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/groups")
public class GroupController {

    private final IGroupService groupService;
    private final IMemberService memberService;

    public GroupController(IGroupService groupService, IMemberService memberService) {
        this.groupService = groupService;
        this.memberService = memberService;
    }

    @GetMapping
    public List<GroupResponse> getMine(Principal user) {
        return groupService.findMine(user.getName());
    }

    @GetMapping("/{groupId}")
    public GroupResponse getById(@PathVariable Long groupId, Principal user) {
        return groupService.findById(groupId, user.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GroupResponse create(@Valid @RequestBody CreateGroupRequest request, Principal user) {
        return groupService.create(request, user.getName());
    }

    @PutMapping("/{groupId}")
    public GroupResponse update(@PathVariable Long groupId, @Valid @RequestBody UpdateGroupRequest request, Principal user) {
        return groupService.update(groupId, request, user.getName());
    }

    @DeleteMapping("/{groupId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long groupId, Principal user) {
        groupService.delete(groupId, user.getName());
    }

    @PostMapping("/{groupId}/leave")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leave(@PathVariable Long groupId, Principal user) {
        memberService.leave(groupId, user.getName());
    }
}
