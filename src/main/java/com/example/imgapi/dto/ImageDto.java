package com.example.imgapi.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

/**
 * Response DTO for image metadata returned from our API.
 */
@Data @Builder
public class ImageDto {
    private Long id;
    private String link;
    private String title;
    private Instant uploadedAt;
}
