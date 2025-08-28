package com.example.imgapi;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.util.TestPropertyValues;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.core.io.ByteArrayResource;

import java.util.Base64;
import java.util.Map;

import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static com.github.tomakehurst.wiremock.client.WireMock.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ContextConfiguration(initializers = ImgurOAuthUploadIT.Initializer.class)
public class ImgurOAuthUploadIT {

  static WireMockServer wm;

  @Autowired WebTestClient webTestClient;

  @BeforeAll
  static void start() {
    wm = new WireMockServer(options().dynamicPort());
    wm.start();
    WireMock.configureFor("localhost", wm.port());
  }

  @AfterAll
  static void stop() { wm.stop(); }

  public static class Initializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {
    @Override public void initialize(ConfigurableApplicationContext ctx) { }
  }

  @BeforeEach
  void stubs() {
    WireMock.reset();

    stubFor(post(urlEqualTo("/oauth2/token"))
      .withRequestBody(containing("grant_type=authorization_code"))
      .willReturn(aResponse().withHeader("Content-Type","application/json")
        .withBody("{\"access_token\":\"ACCESS123\",\"refresh_token\":\"REFRESH123\",\"expires_in\":3600,\"token_type\":\"bearer\",\"account_username\":\"default\"}")));

    stubFor(post(urlEqualTo("/oauth2/token"))
      .withRequestBody(containing("grant_type=refresh_token"))
      .willReturn(aResponse().withHeader("Content-Type","application/json")
        .withBody("{\"access_token\":\"ACCESS456\",\"refresh_token\":\"REFRESH456\",\"expires_in\":3600,\"token_type\":\"bearer\",\"account_username\":\"default\"}")));

    stubFor(post(urlEqualTo("/image"))
      .withHeader("Authorization", matching("^(Bearer|Client-ID)\s.+$"))
      .willReturn(aResponse().withHeader("Content-Type","application/json")
        .withBody("{\"data\":{\"id\":\"abc123\",\"deletehash\":\"delhash\",\"link\":\"https://i.imgur.com/abc123.png\"},\"success\":true,\"status\":200}")));
    stubFor(delete(urlPathMatching("/image/.*"))
      .withHeader("Authorization", matching("^(Bearer|Client-ID)\s.+$"))
      .willReturn(aResponse().withStatus(200)));
  }

  @Test
  void oauth_then_upload_uses_bearer() {
    TestPropertyValues.of(
        "imgur.base-url=http://localhost:"+wm.port(),
        "imgur.redirect-uri=http://localhost:8080/oauth/imgur/callback"
    ).applyToSystemProperties(() -> {

      webTestClient.post().uri("/api/v1/auth/register")
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(Map.of("username","alice","password","pw123456","fullName","Alice","email","a@x.com"))
          .exchange().expectStatus().is2xxSuccessful();

      webTestClient.get().uri("/oauth/imgur/callback?code=CODE123&state=S")
          .exchange().expectStatus().is3xxRedirection();

      String basic = "Basic " + Base64.getEncoder().encodeToString("alice:pw123456".getBytes());
      var body = new LinkedMultiValueMap<String, Object>();
      body.add("title", "with-oauth");
      body.add("file", new ByteArrayResource("x".getBytes()) { @Override public String getFilename(){ return "a.png"; }});

      webTestClient.post().uri("/api/v1/images")
          .header("Authorization", basic)
          .contentType(MediaType.MULTIPART_FORM_DATA)
          .bodyValue(body)
          .exchange()
          .expectStatus().is2xxSuccessful()
          .expectBody()
          .jsonPath("$.link").isEqualTo("https://i.imgur.com/abc123.png");
    });
  }
}
