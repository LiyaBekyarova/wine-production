package com.winery.service;

import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.winery.model.Role;
import com.winery.model.User;
import com.winery.repository.UserRepository;

@Service
public class UserService implements UserDetailsService {

    private static final Logger log = LogManager.getLogger(UserService.class);

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        User user = users.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException(username));
        return org.springframework.security.core.userdetails.User
                .withUsername(user.getUsername())
                .password(user.getPasswordHash())
                .roles(user.getRole().name())
                .build();
    }

    @Transactional(readOnly = true)
    public List<User> findAll() {
        return users.findAll();
    }

    @Transactional
    public User createStaff(String username, String rawPassword, String fullName, Role role) {
        if (role == Role.ADMIN) {
            throw new IllegalArgumentException("Не може да се създава администратор.");
        }
        return create(username, rawPassword, fullName, role);
    }

    @Transactional
    public void ensureAdminExists(String username, String rawPassword) {
        if (!users.existsByUsername(username)) {
            create(username, rawPassword, "Администратор", Role.ADMIN);
        }
    }

    private User create(String username, String rawPassword, String fullName, Role role) {
        if (users.existsByUsername(username)) {
            throw new IllegalArgumentException("Потребителското име вече е заето.");
        }
        User user = users.save(new User(username, passwordEncoder.encode(rawPassword), fullName, role));
        log.info("Създаден потребител '{}' с роля {}", username, role);
        return user;
    }
}
