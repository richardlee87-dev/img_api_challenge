package com.example.imgapi.imgur;

import lombok.Data;

/**
 * Minimal shape of Imgur's upload response that we care about.
 * Nested Data class mirrors the JSON payload returned by Imgur.
 */
@Data
public class ImgurUploadResponse {
    private ImgurUploadResponse.Data data;
    private boolean success;
    private int status;

    @lombok.Data
    public static class Data {
        private String id;
        private String deletehash;
        private String link;
    }
}
