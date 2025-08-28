package com.example.imgapi.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

/**
 * Response DTO exposing user profile information (never includes password).
 */
@Data @Builder
public class UserDto {
    private Long id;
    private String username;
    private String fullName;
    private String email;
    private Instant createdAt;
}
