package com.example.imgapi.service;

import com.example.imgapi.domain.ImgurToken;
import com.example.imgapi.exception.ImgurException;
import com.example.imgapi.repo.ImgurTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Instant;
import java.util.Map;

@Service @RequiredArgsConstructor
public class ImgurOAuthService {

  private final ImgurTokenRepository tokens;
  private final WebClient.Builder http;

  @Value("${imgur.client-id}")     String clientId;
  @Value("${imgur.client-secret}") String clientSecret;
  @Value("${imgur.redirect-uri}")  String redirectUri;

  private final String oauthBase = "https://api.imgur.com/oauth2";

  public String buildAuthorizationUrl(String state) {
    return oauthBase + "/authorize?client_id=" + clientId + "&response_type=code&state=" + state;
  }

  public ImgurToken exchangeCode(String code) {
    Map resp = http.build().post().uri(oauthBase + "/token")
      .contentType(MediaType.APPLICATION_FORM_URLENCODED)
      .body(BodyInserters.fromFormData("client_id", clientId)
        .with("client_secret", clientSecret)
        .with("grant_type", "authorization_code")
        .with("code", code)
        .with("redirect_uri", redirectUri))
      .retrieve().bodyToMono(Map.class).block();
    return persist(resp);
  }

  public ImgurToken refresh(String accountUsername) {
    var t = tokens.findByAccountUsername(accountUsername)
      .orElseThrow(() -> new ImgurException("No token for: " + accountUsername));
    Map resp = http.build().post().uri(oauthBase + "/token")
      .contentType(MediaType.APPLICATION_FORM_URLENCODED)
      .body(BodyInserters.fromFormData("client_id", clientId)
        .with("client_secret", clientSecret)
        .with("grant_type", "refresh_token")
        .with("refresh_token", t.getRefreshToken()))
      .retrieve().bodyToMono(Map.class).block();
    return persist(resp);
  }

  public ImgurToken getUsableToken(String accountUsername) {
    var t = tokens.findByAccountUsername(accountUsername)
      .orElseThrow(() -> new ImgurException("No token for: " + accountUsername));
    if (t.getExpiresAt().isBefore(Instant.now().plusSeconds(60))) return refresh(accountUsername);
    return t;
  }

  private ImgurToken persist(Map resp) {
    if (resp == null || !resp.containsKey("access_token")) {
      throw new ImgurException("OAuth token exchange failed");
    }
    String access = (String) resp.get("access_token");
    String refresh = (String) resp.get("refresh_token");
    Number expiresIn = (Number) resp.get("expires_in");
    String account = (String) resp.getOrDefault("account_username", "default");

    var t = tokens.findByAccountUsername(account).orElseGet(ImgurToken::new);
    t.setAccountUsername(account);
    t.setAccessToken(access);
    t.setRefreshToken(refresh);
    t.setExpiresAt(Instant.now().plusSeconds(expiresIn == null ? 3600 : expiresIn.longValue()));
    return tokens.save(t);
  }
}
