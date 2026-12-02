package com.team4.procurement.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.team4.procurement.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmail(String email);

    Optional<User> findByEmail(String email);
}