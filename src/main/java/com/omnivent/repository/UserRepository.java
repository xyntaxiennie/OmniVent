package com.omnivent.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.omnivent.model.User;

/** Spring Data generates parameterized SQL for these methods (no SQL injection). */
public interface UserRepository extends JpaRepository<User, Integer> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);
}
