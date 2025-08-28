package com.example.imgapi.service;

import com.example.imgapi.domain.User;
import com.example.imgapi.dto.RegisterRequest;
import com.example.imgapi.dto.UserDto;
import com.example.imgapi.exception.BadRequestException;
import com.example.imgapi.repo.UserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link UserService}.
 * Focuses on registration happy path and duplicate username handling.
 */
public class UserServiceTest {

    @Test
    void register_success() {
        UserRepository repo = mock(UserRepository.class);
        PasswordEncoder enc = mock(PasswordEncoder.class);
        when(repo.existsByUsername("alice")).thenReturn(false);
        when(enc.encode("pw")).thenReturn("hash");

        UserService svc = new UserService(repo, enc);
        RegisterRequest req = new RegisterRequest();
        req.setUsername("alice");
        req.setPassword("pw");
        req.setFullName("Alice");
        req.setEmail("a@x.com");

        UserDto dto = svc.register(req);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(repo).save(captor.capture());
        assertEquals("alice", captor.getValue().getUsername());
        assertEquals("hash", captor.getValue().getPasswordHash());
        assertEquals("Alice", captor.getValue().getFullName());
        assertEquals("a@x.com", captor.getValue().getEmail());
        assertEquals("alice", dto.getUsername());
    }

    @Test
    void register_duplicateUsername() {
        UserRepository repo = mock(UserRepository.class);
        PasswordEncoder enc = mock(PasswordEncoder.class);
        when(repo.existsByUsername("bob")).thenReturn(true);

        UserService svc = new UserService(repo, enc);
        RegisterRequest req = new RegisterRequest();
        req.setUsername("bob");
        req.setPassword("pw");
        req.setFullName("Bob");

        assertThrows(BadRequestException.class, () -> svc.register(req));
    }
}
