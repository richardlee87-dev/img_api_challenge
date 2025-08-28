package com.example.imgapi;

/**
 * Entry point for the Spring Boot application.
 *
 * <p>This class boots the container, discovers all Spring components (@Component, @Service, @Repository,
 * @Controller, etc.), and starts an embedded web server (Tomcat by default). The application exposes
 * a minimal REST API to:
 * <ul>
 *   <li>Register users with BCrypted passwords</li>
 *   <li>Authenticate using Basic or JWT</li>
 *   <li>Upload images to Imgur (via REST), persist metadata locally</li>
 *   <li>List and delete previously uploaded images (ownership enforced)</li>
 * </ul>
 *
 * <p>Profiles:
 * <ul>
 *   <li>Default (H2 in-memory DB) for local development</li>
 *   <li>"postgres" for running against a PostgreSQL instance (e.g., docker-compose)</li>
 * </ul>
 */
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ImgApiApplication {
    /**
     * Main method – delegates to Spring Boot.
     * @param args CLI args (unused)
     */
    public static void main(String[] args) {
        SpringApplication.run(ImgApiApplication.class, args);
    }
}
