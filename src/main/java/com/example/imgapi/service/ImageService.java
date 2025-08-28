package com.example.imgapi.service;

import com.example.imgapi.domain.ImageAsset;
import com.example.imgapi.exception.ForbiddenException;
import com.example.imgapi.exception.NotFoundException;
import com.example.imgapi.imgur.ImgurClient;
import com.example.imgapi.imgur.ImgurUploadResponse;
import com.example.imgapi.repo.ImageAssetRepository;
import com.example.imgapi.repo.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;

/**
 * Core business logic for image upload, listing, and deletion with authorization checks.
 */
@Service
@RequiredArgsConstructor
public class ImageService {

    private final UserRepository userRepository;
    private final ImageAssetRepository imageAssetRepository;
    private final ImgurClient imgurClient;

    /**
     * Upload an image owned by the specified user. Streams bytes to Imgur and persists metadata.
     * @param username owner username
     * @param file     multipart file
     * @param title    optional title
     * @return created image DTO
     */
    @Transactional
    public com.example.imgapi.dto.ImageDto upload(String username, MultipartFile file, String title) {
        var user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("User not found: " + username));
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new RuntimeException("Failed to read file");
        }

        ImgurUploadResponse res = imgurClient.upload(bytes, file.getOriginalFilename(), title);
        var asset = new ImageAsset();
        asset.setImgurId(res.getData().getId());
        asset.setDeleteHash(res.getData().getDeletehash());
        asset.setLink(res.getData().getLink());
        asset.setTitle(title);
        asset.setUploadedAt(Instant.now());
        asset.setOwner(user);
        imageAssetRepository.save(asset);

        return com.example.imgapi.web.ImageMapper.toDto(asset);
    }

    /**
     * List images for a user with pagination.
     * @param username owner username
     * @param page     zero-based page index
     * @param size     page size
     * @return page of image DTOs
     */
    @Transactional(readOnly = true)
    public Page<com.example.imgapi.dto.ImageDto> list(String username, int page, int size) {
        return imageAssetRepository
                .findByOwner_UsernameOrderByUploadedAtDesc(username, PageRequest.of(page, size))
                .map(com.example.imgapi.web.ImageMapper::toDto);
    }

    /**
     * Delete an image if and only if the caller is the owner. Also deletes from Imgur via deletehash.
     * @param username caller
     * @param id       local image id
     */
    @Transactional
    public void delete(String username, Long id) {
        var asset = imageAssetRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Image not found: " + id));
        if (!asset.getOwner().getUsername().equals(username)) {
            throw new ForbiddenException("Not your image");
        }
        imgurClient.deleteByDeleteHash(asset.getDeleteHash());
        imageAssetRepository.delete(asset);
    }
}
