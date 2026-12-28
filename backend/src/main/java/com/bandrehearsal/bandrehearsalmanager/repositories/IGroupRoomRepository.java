package com.bandrehearsal.bandrehearsalmanager.repositories;

import com.bandrehearsal.bandrehearsalmanager.models.GroupRoom;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IGroupRoomRepository extends JpaRepository<GroupRoom, Long> {

    List<GroupRoom> findAllByGroup_IdOrderByNameAscIdAsc(Long groupId);

    Optional<GroupRoom> findByIdAndGroup_Id(Long id, Long groupId);

    void deleteAllByGroup_Id(Long groupId);
}
