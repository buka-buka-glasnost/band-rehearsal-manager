package com.bandrehearsal.bandrehearsalmanager.models;

import jakarta.persistence.*;

/** Whether a member was at a rehearsal. */
@Entity
@Table(name = "group_attendances")
public class GroupAttendance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rehearsal_id")
    private GroupRehearsal rehearsal;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id")
    private Member member;

    @Column(nullable = false)
    private boolean present;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public GroupRehearsal getRehearsal() { return rehearsal; }
    public void setRehearsal(GroupRehearsal rehearsal) { this.rehearsal = rehearsal; }

    public Member getMember() { return member; }
    public void setMember(Member member) { this.member = member; }

    public boolean isPresent() { return present; }
    public void setPresent(boolean present) { this.present = present; }
}
