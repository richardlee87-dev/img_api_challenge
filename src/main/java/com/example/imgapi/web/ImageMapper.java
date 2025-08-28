package com.example.imgapi.web;

import com.example.imgapi.domain.ImageAsset;
import com.example.imgapi.dto.ImageDto;

/**
 * Simple converter for mapping JPA entities to API DTOs.
 */
public class ImageMapper {
    /**
     * Convert a persisted {@link ImageAsset} to an API-facing {@link ImageDto}.
     */
    public static ImageDto toDto(ImageAsset a) {
        return ImageDto.builder()
                .id(a.getId())
                .link(a.getLink())
                .title(a.getTitle())
                .uploadedAt(a.getUploadedAt())
                .build();
    }
}
