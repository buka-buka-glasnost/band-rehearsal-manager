package com.bandrehearsal.bandrehearsalmanager.controllers;

import com.bandrehearsal.bandrehearsalmanager.dto.GroupResponse;
import com.bandrehearsal.bandrehearsalmanager.dto.InvitePreview;
import com.bandrehearsal.bandrehearsalmanager.dto.InviteResponse;
import com.bandrehearsal.bandrehearsalmanager.dto.JoinRequest;
import com.bandrehearsal.bandrehearsalmanager.services.IInviteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

/** Leaders manage the link under /groups/{groupId}/invite; the invited person uses /invites/{token}. */
@RestController
public class InviteController {

    private final IInviteService inviteService;

    public InviteController(IInviteService inviteService) {
        this.inviteService = inviteService;
    }

    /** 204 when the group has no active link. */
    @GetMapping("/groups/{groupId}/invite")
    public ResponseEntity<InviteResponse> getActive(@PathVariable Long groupId, Principal user) {
        return inviteService.findActive(groupId, user.getName())
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping("/groups/{groupId}/invite")
    public InviteResponse replace(@PathVariable Long groupId, Principal user) {
        return inviteService.replace(groupId, user.getName());
    }

    @DeleteMapping("/groups/{groupId}/invite")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@PathVariable Long groupId, Principal user) {
        inviteService.revoke(groupId, user.getName());
    }

    @GetMapping("/invites/{token}")
    public InvitePreview preview(@PathVariable String token, Principal user) {
        return inviteService.preview(token, user.getName());
    }

    @PostMapping("/invites/{token}/join")
    public GroupResponse join(@PathVariable String token, @Valid @RequestBody JoinRequest request, Principal user) {
        return inviteService.join(token, request, user.getName());
    }
}
