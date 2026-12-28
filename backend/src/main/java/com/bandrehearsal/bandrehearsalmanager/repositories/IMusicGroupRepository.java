package com.bandrehearsal.bandrehearsalmanager.repositories;

import com.bandrehearsal.bandrehearsalmanager.models.MusicGroup;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IMusicGroupRepository extends JpaRepository<MusicGroup, Long> {
}
