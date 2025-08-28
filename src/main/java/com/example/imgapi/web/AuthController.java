package com.example.imgapi.web;

import com.example.imgapi.dto.LoginRequest;
import com.example.imgapi.dto.RegisterRequest;
import com.example.imgapi.dto.TokenResponse;
import com.example.imgapi.dto.UserDto;
import com.example.imgapi.service.UserService;
import com.example.imgapi.security.JwtService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * REST endpoints for registration and JWT login.
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final AuthenticationManager authManager;
    private final JwtService jwtService;

    /**
     * Register a new user account.
     */
    @PostMapping("/register")
    public UserDto register(@Valid @RequestBody RegisterRequest req) {
        return userService.register(req);
    }

    /**
     * Authenticate with username/password and return a signed JWT.
     */
    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest req) {
        Authentication auth = authManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.getUsername(), req.getPassword()));
        String token = jwtService.generateToken(auth.getName());
        return new TokenResponse(token);
    }
}
