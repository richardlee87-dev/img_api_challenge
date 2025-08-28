package com.example.imgapi.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * JPA entity representing a single uploaded image's metadata.
 *
 * <p>We do not store the raw image; instead, we call Imgur's REST API and persist the returned identifiers:
 * <ul>
 *   <li>{@code imgurId} – the image id on Imgur</li>
 *   <li>{@code deleteHash} – a secret token required to delete the image without OAuth</li>
 *   <li>{@code link} – the public URL to access the image</li>
 * </ul>
 * Ownership is enforced at the service layer – only the owner can delete or list their images.
 */
@Entity
@Table(name = "image_assets")
@Getter @Setter @NoArgsConstructor
public class ImageAsset {

    /** Surrogate primary key. */
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Imgur's image id. */
    @Column(nullable = false)
    private String imgurId;

    /** Imgur's deletehash used to delete the image via API. */
    @Column(nullable = false)
    private String deleteHash;

    /** Public link (URL) to the uploaded image on Imgur. */
    @Column(nullable = false)
    private String link;

    /** Optional title supplied during upload. */
    private String title;

    /** Upload time (set when persisting). */
    private Instant uploadedAt;

    /** Owner of this image metadata. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id")
    private User owner;
}
