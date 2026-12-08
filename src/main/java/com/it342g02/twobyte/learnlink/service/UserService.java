package com.it342g02.twobyte.learnlink.service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.it342g02.twobyte.learnlink.dto.AuthResponse;
import com.it342g02.twobyte.learnlink.dto.LoginRequest;
import com.it342g02.twobyte.learnlink.dto.RegisterRequest;
import com.it342g02.twobyte.learnlink.entity.UserEntity;
import com.it342g02.twobyte.learnlink.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        String role = normalizeRole(request.role());
        validateBcryptPasswordLength(request.password());

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }

        UserEntity user = new UserEntity(
                request.fullName().trim(),
                email,
                passwordEncoder.encode(request.password()),
                role);

        try {
            return toResponse(userRepository.saveAndFlush(user));
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An account with this email already exists.",
                    exception);
        }
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw invalidCredentials();
        }

        String email = normalizeEmail(request.email());
        UserEntity user = userRepository.findByEmail(email)
                .orElseThrow(this::invalidCredentials);

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw invalidCredentials();
        }

        return toResponse(user);
    }

    private String normalizeRole(String role) {
        String normalized = role.trim();
        if ("student".equalsIgnoreCase(normalized)) {
            return "Student";
        }
        if ("teacher".equalsIgnoreCase(normalized)) {
            return "Teacher";
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Role must be Student or Teacher.");
    }

    private void validateBcryptPasswordLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must be no more than 72 UTF-8 bytes.");
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private ResponseStatusException invalidCredentials() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
    }

    private AuthResponse toResponse(UserEntity user) {
        return new AuthResponse(user.getUserId(), user.getFullName(), user.getEmail(), user.getRole());
    }
}
