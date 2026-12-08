package com.it342g02.twobyte.learnlink.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.server.ResponseStatusException;

import com.it342g02.twobyte.learnlink.dto.AuthResponse;
import com.it342g02.twobyte.learnlink.dto.LoginRequest;
import com.it342g02.twobyte.learnlink.dto.RegisterRequest;
import com.it342g02.twobyte.learnlink.service.UserService;

class AuthControllerTest {

    private final UserService userService = mock(UserService.class);
    private final SecurityContextRepository securityContextRepository = mock(SecurityContextRepository.class);
    private final AuthController controller = new AuthController(userService, securityContextRepository);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void loginCreatesSessionAndTeacherAuthorityFromServiceAccountRole() {
        AuthResponse account = new AuthResponse(51L, "Teacher One", "teacher@example.com", "Teacher");
        when(userService.login(new LoginRequest("teacher@example.com", "password123"))).thenReturn(account);
        HttpServletRequest request = new MockHttpServletRequest();
        HttpServletResponse response = new MockHttpServletResponse();

        AuthResponse result = controller.login(
                new LoginRequest("teacher@example.com", "password123"),
                request,
                response);

        assertEquals(account, result);
        assertEquals(51L, request.getSession(false).getAttribute("userId"));

        ArgumentCaptor<SecurityContext> contextCaptor = ArgumentCaptor.forClass(SecurityContext.class);
        verify(securityContextRepository).saveContext(contextCaptor.capture(), org.mockito.ArgumentMatchers.eq(request),
                org.mockito.ArgumentMatchers.eq(response));
        Authentication authentication = contextCaptor.getValue().getAuthentication();
        assertEquals(account, authentication.getPrincipal());
        assertEquals(List.of("ROLE_TEACHER"),
                authentication.getAuthorities().stream().map(Object::toString).toList());
    }

    @Test
    void registerReturnsCreatedWithoutReturningPassword() {
        RegisterRequest request = new RegisterRequest(
                "Student One", "student@example.com", "password123", "Student");
        AuthResponse account = new AuthResponse(61L, "Student One", "student@example.com", "Student");
        when(userService.register(request)).thenReturn(account);

        var response = controller.register(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(account, response.getBody());
        verify(userService).register(request);
    }

    @Test
    void currentUserRequiresAnAuthenticatedAuthResponsePrincipal() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                controller::me);

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
    }
}
