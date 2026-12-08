package com.it342g02.twobyte.learnlink.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.it342g02.twobyte.learnlink.dto.AuthResponse;
import com.it342g02.twobyte.learnlink.dto.StudentDashboardResponse;
import com.it342g02.twobyte.learnlink.service.StudentDashboardService;

@RestController
@RequestMapping("/student/api")
public class StudentDashboardController {

    private final StudentDashboardService studentDashboardService;

    public StudentDashboardController(StudentDashboardService studentDashboardService) {
        this.studentDashboardService = studentDashboardService;
    }

    @GetMapping("/dashboard")
    public StudentDashboardResponse getDashboard(Authentication authentication) {
        AuthResponse student = requireStudent(authentication);
        return studentDashboardService.getDashboard(student.userId());
    }

    private AuthResponse requireStudent(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof AuthResponse user)
                || user.userId() == null
                || user.userId() <= 0) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }
        if (!"Student".equals(user.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only students can view this dashboard.");
        }
        return user;
    }
}
