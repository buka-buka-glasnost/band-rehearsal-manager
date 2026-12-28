package com.bandrehearsal.bandrehearsalmanager.repositories;

import com.bandrehearsal.bandrehearsalmanager.models.GroupAttendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface IGroupAttendanceRepository extends JpaRepository<GroupAttendance, Long> {

    boolean existsByMember_Id(Long memberId);

    boolean existsByRehearsal_Id(Long rehearsalId);

    boolean existsByMember_IdAndRehearsal_Id(Long memberId, Long rehearsalId);

    boolean existsByMember_IdAndRehearsal_IdAndIdNot(Long memberId, Long rehearsalId, Long id);

    Optional<GroupAttendance> findByIdAndRehearsal_Group_Id(Long id, Long groupId);

    @Query("select a from GroupAttendance a join fetch a.member join fetch a.rehearsal r join fetch r.group "
            + "left join fetch r.room where r.group.id = :groupId order by r.date desc, a.member.name, a.id")
    List<GroupAttendance> findAllInGroup(Long groupId);
}
