package com.bandrehearsal.bandrehearsalmanager.config;

import com.bandrehearsal.bandrehearsalmanager.models.*;
import com.bandrehearsal.bandrehearsalmanager.repositories.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * With app.seed.enabled, creates two demo accounts and, in an empty database, a demo group.
 * Passwords are hashed here, so no password hashes have to live in an SQL script.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final SeedProperties seed;
    private final IAppUserRepository userRepository;
    private final IMusicGroupRepository groupRepository;
    private final IMemberRepository memberRepository;
    private final IGroupRoomRepository roomRepository;
    private final IGroupRehearsalRepository rehearsalRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(SeedProperties seed,
                           IAppUserRepository userRepository,
                           IMusicGroupRepository groupRepository,
                           IMemberRepository memberRepository,
                           IGroupRoomRepository roomRepository,
                           IGroupRehearsalRepository rehearsalRepository,
                           PasswordEncoder passwordEncoder) {
        this.seed = seed;
        this.userRepository = userRepository;
        this.groupRepository = groupRepository;
        this.memberRepository = memberRepository;
        this.roomRepository = roomRepository;
        this.rehearsalRepository = rehearsalRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        List<MusicGroup> leaderless = groupRepository.findAllWithoutLeader();
        if (!seed.enabled()) {
            leaderless.forEach(group -> log.warn(
                    "Group '{}' (id {}) has no leader, so nobody can open it. Add one to group_members.",
                    group.getName(), group.getId()));
            return;
        }
        AppUser admin = findOrCreate(seed.adminUsername(), seed.adminPassword());
        AppUser user = findOrCreate(seed.userUsername(), seed.userPassword());

        leaderless.forEach(group -> addMember(group, admin, admin.getUsername(), null, MemberRole.LEADER));
        if (groupRepository.count() == 0) {
            createDemoGroup(admin, user);
        }
    }

    private AppUser findOrCreate(String username, String password) {
        return userRepository.findByUsername(username).orElseGet(() -> {
            log.info("Created demo account '{}'", username);
            return userRepository.save(new AppUser(username, passwordEncoder.encode(password)));
        });
    }

    private void createDemoGroup(AppUser admin, AppUser user) {
        MusicGroup group = new MusicGroup();
        group.setName("Plastic Elastic Fantastic");
        group.setType(GroupType.BAND);
        group.setGenre("Gothic Turbo Folk");
        group.setFoundedYear(2012);
        groupRepository.save(group);

        addMember(group, admin, "Ana Accordion", "Accordion", MemberRole.LEADER);
        addMember(group, user, "Uma Drums", "Drums", MemberRole.MEMBER);
        addMember(group, null, "Johnny Jackal", "Harp", MemberRole.MEMBER);
        addMember(group, null, "Mike Muscala", "Bassoon", MemberRole.MEMBER);

        GroupRoom room = new GroupRoom();
        room.setGroup(group);
        room.setName("Tom's Garage");
        room.setAddress("Mechanic Street 11");
        room.setCapacity(6);
        roomRepository.save(room);

        for (int days : new int[]{3, 10}) {
            GroupRehearsal rehearsal = new GroupRehearsal();
            rehearsal.setGroup(group);
            rehearsal.setRoom(room);
            rehearsal.setDate(LocalDate.now().plusDays(days));
            rehearsal.setDurationMinutes(120);
            rehearsalRepository.save(rehearsal);
        }
        log.info("Created the demo group '{}'", group.getName());
    }

    private void addMember(MusicGroup group, AppUser user, String name, String instrument, MemberRole role) {
        Member member = new Member();
        member.setGroup(group);
        member.setUser(user);
        member.setName(name);
        member.setInstrument(instrument);
        member.setRole(role);
        member.setActive(true);
        memberRepository.save(member);
    }
}
