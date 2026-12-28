package com.bandrehearsal.bandrehearsalmanager.repositories;

import com.bandrehearsal.bandrehearsalmanager.models.MusicGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface IMusicGroupRepository extends JpaRepository<MusicGroup, Long> {

    /** Only groups copied from the time of the global admin can be in this state. */
    @Query("select g from MusicGroup g where not exists "
            + "(select m.id from Member m where m.group = g and m.role = 'LEADER' and m.active)")
    List<MusicGroup> findAllWithoutLeader();
}
