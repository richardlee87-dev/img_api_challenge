package com.example.imgapi.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * JPA entity representing an application user.
 *
 * <p>Users authenticate either via HTTP Basic or via a JWT obtained from the /login endpoint.
 * Passwords are stored using BCrypt hashes; the raw password is never persisted.
 */
@Entity
@Table(name = "users", uniqueConstraints = @UniqueConstraint(columnNames = "username"))
@Getter @Setter @NoArgsConstructor
public class User {

    /** Surrogate primary key. */
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Unique username used to log in. */
    @Column(nullable = false, unique = true)
    private String username;

    /** BCrypt-encoded password hash. */
    @Column(nullable = false)
    private String passwordHash;

    /** Optional user display name. */
    private String fullName;

    /** Optional email address. */
    private String email;

    /** Record creation timestamp (managed by Hibernate). */
    @CreationTimestamp
    private Instant createdAt;

    /**
     * All images uploaded by this user.
     * <p>Orphan removal ensures metadata is removed when the image is deleted.
     */
    @OneToMany(mappedBy = "owner", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ImageAsset> images = new ArrayList<>();
}
