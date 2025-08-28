package com.example.imgapi.repo;

import com.example.imgapi.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Spring Data JPA repository for {@link User}.
 * Provides CRUD operations and query derivation by method name.
 */
public interface UserRepository extends JpaRepository<User, Long> {
    /**
     * Find user by username.
     * @param username unique username
     * @return optional user
     */
    Optional<User> findByUsername(String username);

    /**
     * Check if a username is already taken.
     * @param username unique username
     * @return true if exists, false otherwise
     */
    boolean existsByUsername(String username);
}
