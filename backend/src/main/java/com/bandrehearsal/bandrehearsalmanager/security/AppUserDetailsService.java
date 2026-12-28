package com.bandrehearsal.bandrehearsalmanager.security;

import com.bandrehearsal.bandrehearsalmanager.models.AppUser;
import com.bandrehearsal.bandrehearsalmanager.repositories.IAppUserRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

/** Loads users from the "users" table for Spring Security. */
@Service
public class AppUserDetailsService implements UserDetailsService {

    private final IAppUserRepository userRepository;

    public AppUserDetailsService(IAppUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User '" + username + "' not found"));

        // No global roles: GroupAccess decides what the user may do in each group
        return User.withUsername(user.getUsername())
                .password(user.getPassword())
                .authorities(List.of())
                .build();
    }
}
