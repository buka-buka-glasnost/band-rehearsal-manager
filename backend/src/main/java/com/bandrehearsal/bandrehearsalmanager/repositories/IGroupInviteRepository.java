package com.bandrehearsal.bandrehearsalmanager.repositories;

import com.bandrehearsal.bandrehearsalmanager.models.GroupInvite;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IGroupInviteRepository extends JpaRepository<GroupInvite, Long> {
}
