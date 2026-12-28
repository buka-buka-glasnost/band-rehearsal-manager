package com.bandrehearsal.bandrehearsalmanager.repositories;

import com.bandrehearsal.bandrehearsalmanager.models.GroupAttendance;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IGroupAttendanceRepository extends JpaRepository<GroupAttendance, Long> {

    boolean existsByMember_Id(Long memberId);
}
