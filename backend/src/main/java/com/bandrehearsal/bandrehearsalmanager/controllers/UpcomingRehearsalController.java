package com.bandrehearsal.bandrehearsalmanager.controllers;

import com.bandrehearsal.bandrehearsalmanager.dto.RehearsalResponse;
import com.bandrehearsal.bandrehearsalmanager.services.IGroupRehearsalService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

/** The home page: what is next across all of the user's groups. */
@RestController
public class UpcomingRehearsalController {

    private final IGroupRehearsalService rehearsalService;

    public UpcomingRehearsalController(IGroupRehearsalService rehearsalService) {
        this.rehearsalService = rehearsalService;
    }

    /** The client sends its own "today", because the server may be in another time zone. */
    @GetMapping("/my/upcoming-rehearsals")
    public List<RehearsalResponse> getUpcoming(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from, Principal user) {
        return rehearsalService.findUpcoming(user.getName(), from);
    }
}
