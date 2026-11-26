package com.winery.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.winery.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);
}
