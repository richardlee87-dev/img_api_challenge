package com.example.imgapi.service;

import com.example.imgapi.domain.ImageAsset;
import com.example.imgapi.domain.User;
import com.example.imgapi.exception.ForbiddenException;
import com.example.imgapi.imgur.ImgurClient;
import com.example.imgapi.imgur.ImgurUploadResponse;
import com.example.imgapi.repo.ImageAssetRepository;
import com.example.imgapi.repo.UserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.multipart.MultipartFile;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link ImageService} covering ownership checks on delete.
 */
public class ImageServiceTest {

    @Test
    void delete_checksOwnership() {
        UserRepository users = mock(UserRepository.class);
        ImageAssetRepository assets = mock(ImageAssetRepository.class);
        ImgurClient imgur = mock(ImgurClient.class);

        ImageService svc = new ImageService(users, assets, imgur);

        User u = new User();
        u.setUsername("alice");
        ImageAsset asset = new ImageAsset();
        asset.setId(1L);
        asset.setOwner(u);
        asset.setDeleteHash("del");

        when(assets.findById(1L)).thenReturn(Optional.of(asset));

        svc.delete("alice", 1L);
        verify(imgur).deleteByDeleteHash("del");
        verify(assets).delete(asset);
    }

    @Test
    void delete_forbiddenWhenNotOwner() {
        UserRepository users = mock(UserRepository.class);
        ImageAssetRepository assets = mock(ImageAssetRepository.class);
        ImgurClient imgur = mock(ImgurClient.class);

        ImageService svc = new ImageService(users, assets, imgur);

        User u = new User();
        u.setUsername("alice");
        ImageAsset asset = new ImageAsset();
        asset.setId(2L);
        asset.setOwner(u);
        asset.setDeleteHash("del2");

        when(assets.findById(2L)).thenReturn(Optional.of(asset));

        assertThrows(ForbiddenException.class, () -> svc.delete("bob", 2L));
        verifyNoInteractions(imgur);
    }
}
