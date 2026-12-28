package com.bandrehearsal.bandrehearsalmanager.services;

import com.bandrehearsal.bandrehearsalmanager.dto.CreateGroupRequest;
import com.bandrehearsal.bandrehearsalmanager.dto.GroupResponse;
import com.bandrehearsal.bandrehearsalmanager.dto.UpdateGroupRequest;

import java.util.List;

public interface IGroupService {
    List<GroupResponse> findMine(String username);
    GroupResponse findById(Long groupId, String username);
    GroupResponse create(CreateGroupRequest request, String username);
    GroupResponse update(Long groupId, UpdateGroupRequest request, String username);
    void delete(Long groupId, String username);
}
