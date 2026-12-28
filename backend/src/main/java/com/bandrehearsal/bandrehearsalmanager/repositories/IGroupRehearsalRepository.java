package com.bandrehearsal.bandrehearsalmanager.repositories;

import com.bandrehearsal.bandrehearsalmanager.models.GroupRehearsal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface IGroupRehearsalRepository extends JpaRepository<GroupRehearsal, Long> {

    boolean existsByGroup_Id(Long groupId);

    boolean existsByRoom_Id(Long roomId);

    Optional<GroupRehearsal> findByIdAndGroup_Id(Long id, Long groupId);

    @Query("select r from GroupRehearsal r join fetch r.group left join fetch r.room "
            + "where r.group.id = :groupId order by r.date, r.id")
    List<GroupRehearsal> findAllInGroup(Long groupId);

    /** Rehearsals from the given day on, in every group the user is an active member of. */
    @Query("select r from GroupRehearsal r join fetch r.group g left join fetch r.room "
            + "where r.date >= :from and exists (select m.id from Member m "
            + "where m.group = g and m.active and m.user.username = :username) order by r.date, r.id")
    List<GroupRehearsal> findUpcoming(String username, LocalDate from);
}
