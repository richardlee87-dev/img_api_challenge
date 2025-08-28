package com.example.imgapi.imgur;

import com.example.imgapi.exception.ImgurException;
import com.example.imgapi.service.ImgurOAuthService;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Thin HTTP client for Imgur's REST API.
 *
 * <p>Uses Spring's {@link WebClient} to post multipart uploads and perform deletions.
 * Resilience is provided by Resilience4j via {@link Retry} and {@link CircuitBreaker}
 * annotations. If Imgur is flaky or down, the circuit opens and we fail fast with a
 * {@link ImgurException}.
 */
@Component
@RequiredArgsConstructor
public class ImgurClient {

  private final WebClient.Builder webClientBuilder;
  private final ImgurOAuthService oauthService;

    /** Base URL for Imgur API (override with imgur.base-url). */
    @Value("${imgur.base-url:https://api.imgur.com/3}")
    private String baseUrl;

    /** Client ID for anonymous uploads (set IMGUR_CLIENT_ID env var). */
    @Value("${imgur.client-id}")
    private String clientId;

  @Value("${imgur.oauth.account:default}")
  private String defaultAccount;

  private WebClient http() { return webClientBuilder.baseUrl(baseUrl).build(); }

  private String authHeader() {
    try {
      var token = oauthService.getUsableToken(defaultAccount);
      return "Bearer " + token.getAccessToken();
    } catch (Exception ignored) {
      return "Client-ID " + clientId;
    }
  }
  /**
     * Upload an image to Imgur.
     *
     * @param content  raw bytes of the file
     * @param filename original filename for metadata
     * @param title    optional image title
     * @return parsed {@link ImgurUploadResponse}
     */
  @Retry(name = "imgurClient")
  @CircuitBreaker(name = "imgurClient", fallbackMethod = "uploadFallback")
  public ImgurUploadResponse upload(byte[] content, String filename, String title) {
    MultipartBodyBuilder body = new MultipartBodyBuilder();
    body.part("image", new NamedByteArrayResource(content, filename))
        .contentType(MediaType.APPLICATION_OCTET_STREAM);
    body.part("type", "file");
    if (title != null) body.part("title", title);

    try {
      return http().post().uri("/image")
          .header(HttpHeaders.AUTHORIZATION, authHeader())
          .contentType(MediaType.MULTIPART_FORM_DATA)
          .body(BodyInserters.fromMultipartData(body.build()))
          .retrieve()
          .bodyToMono(ImgurUploadResponse.class)
          .block();
    } catch (Exception e) {
      throw new ImgurException("Upload failed: " + e.getMessage());
    }
  }
  private ImgurUploadResponse uploadFallback(byte[] content, String filename, String title, Throwable t) {
    throw new ImgurException("Imgur upload unavailable: " + t.getMessage());
  }
  
  /**
     * Delete an image on Imgur via its deletehash.
     *
     * @param deleteHash secret token returned on upload
     */
  @Retry(name = "imgurClient")
  @CircuitBreaker(name = "imgurClient", fallbackMethod = "deleteFallback")
  public void deleteByDeleteHash(String deleteHash) {
    try {
      http().delete().uri("/image/{dh}", deleteHash)
          .header(HttpHeaders.AUTHORIZATION, authHeader())
          .retrieve()
          .bodyToMono(Void.class)
          .block();
    } catch (Exception e) {
      throw new ImgurException("Delete failed: " + e.getMessage());
    }
  }
  private void deleteFallback(String deleteHash, Throwable t) {
    throw new ImgurException("Imgur delete unavailable: " + t.getMessage());
  }
 
 /**
     * Simple ByteArrayResource that preserves a filename for multipart form-data.
     */
  static class NamedByteArrayResource extends ByteArrayResource {
    private final String filename;
    public NamedByteArrayResource(byte[] bytes, String filename) { super(bytes); this.filename = filename; }
    @Override public String getFilename() { return filename; }
  }
}
