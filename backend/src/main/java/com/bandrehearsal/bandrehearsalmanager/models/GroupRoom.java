package com.bandrehearsal.bandrehearsalmanager.models;

import jakarta.persistence.*;

/** A rehearsal room as one group knows it. */
@Entity
@Table(name = "group_rooms")
public class GroupRoom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id")
    private MusicGroup group;

    private String name;

    private String address;

    private Integer capacity;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public MusicGroup getGroup() { return group; }
    public void setGroup(MusicGroup group) { this.group = group; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public Integer getCapacity() { return capacity; }
    public void setCapacity(Integer capacity) { this.capacity = capacity; }
}
