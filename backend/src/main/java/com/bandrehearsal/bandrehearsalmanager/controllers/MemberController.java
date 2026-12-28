package com.bandrehearsal.bandrehearsalmanager.controllers;

import com.bandrehearsal.bandrehearsalmanager.dto.MemberRequest;
import com.bandrehearsal.bandrehearsalmanager.dto.MemberResponse;
import com.bandrehearsal.bandrehearsalmanager.dto.MemberRoleRequest;
import com.bandrehearsal.bandrehearsalmanager.services.IMemberService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/groups/{groupId}/members")
public class MemberController {

    private final IMemberService memberService;

    public MemberController(IMemberService memberService) {
        this.memberService = memberService;
    }

    @GetMapping
    public List<MemberResponse> getList(@PathVariable Long groupId, Principal user) {
        return memberService.findAll(groupId, user.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MemberResponse create(@PathVariable Long groupId, @Valid @RequestBody MemberRequest request, Principal user) {
        return memberService.create(groupId, request, user.getName());
    }

    @PutMapping("/{id}")
    public MemberResponse update(@PathVariable Long groupId, @PathVariable Long id,
                                 @Valid @RequestBody MemberRequest request, Principal user) {
        return memberService.update(groupId, id, request, user.getName());
    }

    @PutMapping("/{id}/role")
    public MemberResponse changeRole(@PathVariable Long groupId, @PathVariable Long id,
                                     @Valid @RequestBody MemberRoleRequest request, Principal user) {
        return memberService.changeRole(groupId, id, request.role(), user.getName());
    }

    @PostMapping("/{id}/unlink")
    public MemberResponse unlink(@PathVariable Long groupId, @PathVariable Long id, Principal user) {
        return memberService.unlink(groupId, id, user.getName());
    }

    @PostMapping("/{id}/restore")
    public MemberResponse restore(@PathVariable Long groupId, @PathVariable Long id, Principal user) {
        return memberService.restore(groupId, id, user.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long groupId, @PathVariable Long id, Principal user) {
        memberService.remove(groupId, id, user.getName());
    }
}
