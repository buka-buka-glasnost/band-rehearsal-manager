package com.bandrehearsal.bandrehearsalmanager.models;

import jakarta.persistence.*;

import java.time.LocalDate;

/** One rehearsal of one group. */
@Entity
@Table(name = "group_rehearsals")
public class GroupRehearsal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id")
    private MusicGroup group;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id")
    private GroupRoom room;

    private LocalDate date;

    private Integer durationMinutes;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public MusicGroup getGroup() { return group; }
    public void setGroup(MusicGroup group) { this.group = group; }

    public GroupRoom getRoom() { return room; }
    public void setRoom(GroupRoom room) { this.room = room; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
}
