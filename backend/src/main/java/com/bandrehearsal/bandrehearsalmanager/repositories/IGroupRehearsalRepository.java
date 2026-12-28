package com.bandrehearsal.bandrehearsalmanager.repositories;

import com.bandrehearsal.bandrehearsalmanager.models.GroupRehearsal;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IGroupRehearsalRepository extends JpaRepository<GroupRehearsal, Long> {

    boolean existsByGroup_Id(Long groupId);
}
