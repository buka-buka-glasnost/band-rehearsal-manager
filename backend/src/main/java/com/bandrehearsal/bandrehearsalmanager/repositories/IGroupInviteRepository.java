package com.bandrehearsal.bandrehearsalmanager.repositories;

import com.bandrehearsal.bandrehearsalmanager.models.GroupInvite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface IGroupInviteRepository extends JpaRepository<GroupInvite, Long> {

    Optional<GroupInvite> findByToken(String token);

    /**
     * Locks the invite until the transaction ends, so people join a group one at a time.
     * Must be the first query of the transaction: later reads then see everything committed before the lock.
     */
    @Query(value = "SELECT group_id FROM group_invites WHERE token = :token FOR UPDATE", nativeQuery = true)
    Optional<Long> lockByToken(String token);

    /** Runs at once and does nothing when there is no link. */
    @Modifying
    @Query("delete from GroupInvite i where i.groupId = :groupId")
    void revoke(Long groupId);
}
