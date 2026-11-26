package com.winery.config;

import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.winery.entity.BottleType;
import com.winery.entity.Role;
import com.winery.entity.User;
import com.winery.repository.BottleTypeRepository;
import com.winery.repository.RoleRepository;
import com.winery.repository.UserRepository;

import lombok.extern.log4j.Log4j2;

@Component
@Log4j2
public class DataInitializer implements CommandLineRunner {

    private static final List<String> ROLE_NAMES = List.of(Role.ADMIN, Role.OPERATOR, Role.WAREHOUSE_KEEPER);
    private static final List<Integer> BOTTLE_VOLUMES_ML = List.of(750, 375, 200, 187);

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final BottleTypeRepository bottleTypeRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.username}")
    private String adminUsername;

    @Value("${app.admin.password}")
    private String adminPassword;

    @Value("${app.admin.email}")
    private String adminEmail;

    public DataInitializer(RoleRepository roleRepository, UserRepository userRepository,
            BottleTypeRepository bottleTypeRepository, PasswordEncoder passwordEncoder) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.bottleTypeRepository = bottleTypeRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        for (String roleName : ROLE_NAMES) {
            if (roleRepository.findByName(roleName).isEmpty()) {
                roleRepository.save(new Role(roleName));
            }
        }
        for (int volumeMl : BOTTLE_VOLUMES_ML) {
            if (!bottleTypeRepository.existsByVolumeMl(volumeMl)) {
                bottleTypeRepository.save(new BottleType(volumeMl));
            }
        }
        if (!userRepository.existsByUsername(adminUsername)) {
            User admin = new User();
            admin.setName("Administrator");
            admin.setUsername(adminUsername);
            admin.setEmail(adminEmail);
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setRoles(Set.of(roleRepository.findByName(Role.ADMIN).orElseThrow()));
            userRepository.save(admin);
            log.info("Created initial administrator '{}'", adminUsername);
        }
    }
}
