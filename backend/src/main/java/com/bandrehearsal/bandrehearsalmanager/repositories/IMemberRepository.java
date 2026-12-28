package com.bandrehearsal.bandrehearsalmanager.repositories;

import com.bandrehearsal.bandrehearsalmanager.models.Member;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface IMemberRepository extends JpaRepository<Member, Long> {

    @Query("select m from Member m join fetch m.group where m.group.id = :groupId and m.user.username = :username and m.active")
    Optional<Member> findActive(Long groupId, String username);

    @Query("select m from Member m join fetch m.group g where m.user.username = :username and m.active order by g.name, g.id")
    List<Member> findAllActive(String username);

    @Query("select m from Member m where m.group.id = :groupId order by m.active desc, m.name, m.id")
    List<Member> findAllInGroup(Long groupId);

    Optional<Member> findByIdAndGroup_Id(Long id, Long groupId);

    /**
     * Ids of the group's leaders, locked until the transaction ends. A locking read always sees the latest
     * committed rows, so two leaders who leave at the same moment cannot both pass the check.
     * Native SQL, because Hibernate's "for update of" does not work on MariaDB.
     */
    @Query(value = "SELECT id FROM group_members WHERE group_id = :groupId AND role = 'LEADER' AND active = TRUE "
            + "ORDER BY id FOR UPDATE", nativeQuery = true)
    List<Long> lockLeaderIds(Long groupId);

    void deleteAllByGroup_Id(Long groupId);
}
