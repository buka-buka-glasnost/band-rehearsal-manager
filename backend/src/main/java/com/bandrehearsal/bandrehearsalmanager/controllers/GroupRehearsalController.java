package com.bandrehearsal.bandrehearsalmanager.controllers;

import com.bandrehearsal.bandrehearsalmanager.dto.RehearsalRequest;
import com.bandrehearsal.bandrehearsalmanager.dto.RehearsalResponse;
import com.bandrehearsal.bandrehearsalmanager.services.IGroupRehearsalService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/groups/{groupId}/rehearsals")
public class GroupRehearsalController {

    private final IGroupRehearsalService rehearsalService;

    public GroupRehearsalController(IGroupRehearsalService rehearsalService) {
        this.rehearsalService = rehearsalService;
    }

    @GetMapping
    public List<RehearsalResponse> getList(@PathVariable Long groupId, Principal user) {
        return rehearsalService.findAll(groupId, user.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RehearsalResponse create(@PathVariable Long groupId, @Valid @RequestBody RehearsalRequest request, Principal user) {
        return rehearsalService.create(groupId, request, user.getName());
    }

    @PutMapping("/{id}")
    public RehearsalResponse update(@PathVariable Long groupId, @PathVariable Long id,
                              @Valid @RequestBody RehearsalRequest request, Principal user) {
        return rehearsalService.update(groupId, id, request, user.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long groupId, @PathVariable Long id, Principal user) {
        rehearsalService.delete(groupId, id, user.getName());
    }
}
