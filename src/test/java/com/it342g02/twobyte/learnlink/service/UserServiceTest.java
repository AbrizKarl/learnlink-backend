package com.it342g02.twobyte.learnlink.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import com.it342g02.twobyte.learnlink.dto.AuthResponse;
import com.it342g02.twobyte.learnlink.dto.LoginRequest;
import com.it342g02.twobyte.learnlink.dto.RegisterRequest;
import com.it342g02.twobyte.learnlink.entity.UserEntity;
import com.it342g02.twobyte.learnlink.repository.UserRepository;

class UserServiceTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final UserService userService = new UserService(userRepository, passwordEncoder);

    @Test
    void registerAcceptsTeacherRoleAndStoresOnlyBcryptHash() {
        when(userRepository.existsByEmail("teacher@example.com")).thenReturn(false);
        when(userRepository.saveAndFlush(any(UserEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AuthResponse response = userService.register(
                new RegisterRequest(" Teacher One ", " Teacher@Example.com ", "password123", "teacher"));

        org.mockito.ArgumentCaptor<UserEntity> userCaptor =
                org.mockito.ArgumentCaptor.forClass(UserEntity.class);
        org.mockito.Mockito.verify(userRepository).saveAndFlush(userCaptor.capture());
        UserEntity saved = userCaptor.getValue();

        assertEquals("Teacher One", saved.getFullName());
        assertEquals("teacher@example.com", saved.getEmail());
        assertEquals("Teacher", saved.getRole());
        assertNotEquals("password123", saved.getPassword());
        org.junit.jupiter.api.Assertions.assertTrue(passwordEncoder.matches("password123", saved.getPassword()));
        assertEquals("Teacher", response.role());
        assertEquals("teacher@example.com", response.email());
    }

    @Test
    void registerAcceptsStudentRole() {
        when(userRepository.existsByEmail("student@example.com")).thenReturn(false);
        when(userRepository.saveAndFlush(any(UserEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AuthResponse response = userService.register(
                new RegisterRequest("Student One", "student@example.com", "password123", "Student"));

        assertEquals("Student", response.role());
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(userRepository.existsByEmail("taken@example.com")).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.register(
                        new RegisterRequest("Student One", "taken@example.com", "password123", "Student")));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void registerRejectsUnsupportedRole() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.register(
                        new RegisterRequest("Other User", "other@example.com", "password123", "Admin")));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void loginReturnsAccountWithoutPasswordHashWhenPasswordMatches() {
        UserEntity user = mock(UserEntity.class);
        when(userRepository.findByEmail("teacher@example.com")).thenReturn(Optional.of(user));
        when(user.getUserId()).thenReturn(41L);
        when(user.getFullName()).thenReturn("Teacher One");
        when(user.getEmail()).thenReturn("teacher@example.com");
        when(user.getRole()).thenReturn("Teacher");
        when(user.getPassword()).thenReturn(passwordEncoder.encode("password123"));

        AuthResponse response = userService.login(new LoginRequest("Teacher@Example.com", "password123"));

        assertEquals(41L, response.userId());
        assertEquals("Teacher One", response.name());
        assertEquals("teacher@example.com", response.email());
        assertEquals("Teacher", response.role());
    }

    @Test
    void loginRejectsInvalidCredentials() {
        UserEntity user = mock(UserEntity.class);
        when(userRepository.findByEmail("teacher@example.com")).thenReturn(Optional.of(user));
        when(user.getPassword()).thenReturn(passwordEncoder.encode("correct-password"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.login(new LoginRequest("teacher@example.com", "wrong-password")));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
    }

    @Test
    void loginUsesSameErrorForUnknownEmail() {
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> userService.login(new LoginRequest("missing@example.com", "password123")));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
    }
}
