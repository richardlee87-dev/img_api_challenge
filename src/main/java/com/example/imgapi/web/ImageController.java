package com.example.imgapi.web;

import com.example.imgapi.dto.ImageDto;
import com.example.imgapi.service.ImageService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.security.Principal;

/**
 * REST endpoints for image operations (upload, list, delete).
 * Authentication is required via Basic or Bearer JWT.
 */
@RestController
@RequestMapping("/api/v1/images")
@RequiredArgsConstructor
public class ImageController {

    private final ImageService imageService;

    /**
     * Upload a multipart image file and return stored metadata.
     */
    @PostMapping(consumes = {"multipart/form-data"})
    public ImageDto upload(@RequestPart("file") MultipartFile file,
                           @RequestPart(value = "title", required = false) String title,
                           Principal principal) {
        return imageService.upload(principal.getName(), file, title);
    }

    /**
     * List the current user's images with pagination.
     */
    @GetMapping
    public Page<ImageDto> list(@RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "20") int size,
                               Principal principal) {
        return imageService.list(principal.getName(), page, size);
    }

    /**
     * Delete a specific image by its local id.
     */
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id, Principal principal) {
        imageService.delete(principal.getName(), id);
    }
}
