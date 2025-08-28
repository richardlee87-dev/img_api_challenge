package com.example.imgapi.service;

import com.example.imgapi.domain.User;
import com.example.imgapi.dto.RegisterRequest;
import com.example.imgapi.dto.UserDto;
import com.example.imgapi.exception.BadRequestException;
import com.example.imgapi.repo.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Application service for user-related operations (registration, conversion to DTO).
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Create a new user account after validating uniqueness and hashing the password.
     * @param req registration request
     * @return newly created user's DTO
     */
    @Transactional
    public UserDto register(RegisterRequest req) {
        if (userRepository.existsByUsername(req.getUsername())) {
            throw new BadRequestException("Username already taken");
        }
        User user = new User();
        user.setUsername(req.getUsername());
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setFullName(req.getFullName());
        user.setEmail(req.getEmail());
        userRepository.save(user);
        return toDto(user);
    }

    /** Convert the entity to a safe DTO. */
    public static UserDto toDto(User u) {
        return UserDto.builder()
                .id(u.getId())
                .username(u.getUsername())
                .fullName(u.getFullName())
                .email(u.getEmail())
                .createdAt(u.getCreatedAt())
                .build();
    }
}
