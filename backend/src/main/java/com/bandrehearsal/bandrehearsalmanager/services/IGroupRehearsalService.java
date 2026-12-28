package com.bandrehearsal.bandrehearsalmanager.services;

import com.bandrehearsal.bandrehearsalmanager.dto.RehearsalRequest;
import com.bandrehearsal.bandrehearsalmanager.dto.RehearsalResponse;

import java.time.LocalDate;
import java.util.List;

public interface IGroupRehearsalService {
    List<RehearsalResponse> findAll(Long groupId, String username);
    RehearsalResponse create(Long groupId, RehearsalRequest request, String username);
    RehearsalResponse update(Long groupId, Long id, RehearsalRequest request, String username);
    void delete(Long groupId, Long id, String username);
    List<RehearsalResponse> findUpcoming(String username, LocalDate from);
}
