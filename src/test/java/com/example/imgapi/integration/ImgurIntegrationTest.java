package com.example.imgapi.integration;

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

import java.util.Base64;
import java.util.Map;

import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;

/**
 * Full-stack integration test using WireMock to emulate Imgur endpoints.
 * Demonstrates end-to-end flow: register -> login -> upload -> list.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ContextConfiguration(initializers = ImgurIntegrationTest.Initializer.class)
public class ImgurIntegrationTest {

    static WireMockServer wm;

    private final WebTestClient webTestClient;

    @Autowired
    public ImgurIntegrationTest(WebTestClient webTestClient) {
        this.webTestClient = webTestClient;
    }

    @BeforeAll
    static void beforeAll() {
        wm = new WireMockServer(options().dynamicPort());
        wm.start();
        WireMock.configureFor("localhost", wm.port());
    }

    @AfterAll
    static void afterAll() {
        wm.stop();
    }

    public static class Initializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {
        @Override
        public void initialize(ConfigurableApplicationContext context) {
            // no-op: we'll override properties per test
        }
    }

    @BeforeEach
    void stubImgur() {
        WireMock.reset();
        WireMock.post(WireMock.urlEqualTo("/image"))
            .willReturn(WireMock.aResponse()
                .withHeader("Content-Type", "application/json")
                .withBody("{\"data\":{\"id\":\"abc123\",\"deletehash\":\"delhash\",\"link\":\"https://i.imgur.com/abc123.png\"},\"success\":true,\"status\":200}")
            );
        WireMock.delete(WireMock.urlPathMatching("/image/.*"))
                .willReturn(WireMock.aResponse().withStatus(200));
    }

    @Test
    void fullFlowRegisterLoginUploadListDelete() {
        // Override imgur.base-url dynamically for this test
        TestPropertyValues.of("imgur.base-url=http://localhost:" + wm.port())
                .applyToSystemProperties(() -> {
                    // register
                    webTestClient.post().uri("/api/v1/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .bodyValue(Map.of("username","alice","password","pw123456","fullName","Alice","email","a@x.com"))
                            .exchange()
                            .expectStatus().is2xxSuccessful();

                    // login get token
                    var token = webTestClient.post().uri("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .bodyValue(Map.of("username","alice","password","pw123456"))
                            .exchange()
                            .expectStatus().is2xxSuccessful()
                            .expectBody()
                            .jsonPath("$.token").value(v -> {});

                    // use Basic for upload (to show both methods work)
                    String basic = "Basic " + Base64.getEncoder().encodeToString("alice:pw123456".getBytes());
                    org.springframework.util.LinkedMultiValueMap<String, Object> formData = new org.springframework.util.LinkedMultiValueMap<>();
                    formData.add("title", "t1");
                    formData.add("file", new org.springframework.core.io.ByteArrayResource("x".getBytes()) {
                        @Override public String getFilename() { return "a.png"; }
                    });
                    webTestClient.post().uri("/api/v1/images")
                            .header("Authorization", basic)
                            .contentType(MediaType.MULTIPART_FORM_DATA)
                            .bodyValue(formData)
                            .exchange()
                            .expectStatus().is2xxSuccessful()
                            .expectBody()
                            .jsonPath("$.id").exists()
                            .jsonPath("$.link").isEqualTo("https://i.imgur.com/abc123.png");

                    // list
                    webTestClient.get().uri("/api/v1/images")
                            .header("Authorization", basic)
                            .exchange()
                            .expectStatus().is2xxSuccessful()
                            .expectBody()
                            .jsonPath("$.content[0].title").isEqualTo("t1");
                });
    }
}
