package com.example.imgapi.repo;

import com.example.imgapi.domain.ImageAsset;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository for {@link ImageAsset} providing pagination and derived queries.
 */
public interface ImageAssetRepository extends JpaRepository<ImageAsset, Long> {

    /**
     * Find images belonging to a given username, most recent first.
     * @param username owner's username
     * @param pageable paging options
     * @return page of image DTOs
     */
    Page<ImageAsset> findByOwner_UsernameOrderByUploadedAtDesc(String username, Pageable pageable);
}
