package com.it342g02.twobyte.learnlink.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.it342g02.twobyte.learnlink.dto.AssignSubjectRequest;
import com.it342g02.twobyte.learnlink.dto.AuthResponse;
import com.it342g02.twobyte.learnlink.dto.ClassResponse;
import com.it342g02.twobyte.learnlink.dto.ClassSubjectResponse;
import com.it342g02.twobyte.learnlink.dto.CreateClassRequest;
import com.it342g02.twobyte.learnlink.dto.EnrollStudentRequest;
import com.it342g02.twobyte.learnlink.dto.StudentEnrollmentResponse;
import com.it342g02.twobyte.learnlink.service.ClassManagementService;

@RestController
@RequestMapping("/class/api")
public class ClassManagementController {

    private static final String TEACHER_ROLE = "Teacher";
    private static final String STUDENT_ROLE = "Student";

    private final ClassManagementService classManagementService;

    public ClassManagementController(ClassManagementService classManagementService) {
        this.classManagementService = classManagementService;
    }

    @PostMapping("/create")
    @ResponseStatus(HttpStatus.CREATED)
    public ClassResponse createClass(
            @Valid @RequestBody CreateClassRequest request,
            Authentication authentication) {
        AuthResponse teacher = requireRole(authentication, TEACHER_ROLE);
        return classManagementService.createClass(request, teacher.userId());
    }

    @GetMapping("/my-classes")
    public List<ClassResponse> getTeacherClasses(Authentication authentication) {
        AuthResponse teacher = requireRole(authentication, TEACHER_ROLE);
        return classManagementService.getTeacherClasses(teacher.userId());
    }

    @PostMapping("/{classId}/subjects")
    @ResponseStatus(HttpStatus.CREATED)
    public ClassSubjectResponse assignSubject(
            @PathVariable Long classId,
            @Valid @RequestBody AssignSubjectRequest request,
            Authentication authentication) {
        AuthResponse teacher = requireRole(authentication, TEACHER_ROLE);
        return classManagementService.assignSubject(classId, request, teacher.userId());
    }

    @PostMapping("/{classId}/enrollments")
    @ResponseStatus(HttpStatus.CREATED)
    public StudentEnrollmentResponse enrollStudent(
            @PathVariable Long classId,
            @Valid @RequestBody EnrollStudentRequest request,
            Authentication authentication) {
        AuthResponse teacher = requireRole(authentication, TEACHER_ROLE);
        return classManagementService.enrollStudent(classId, request, teacher.userId());
    }

    @GetMapping("/my-enrollment")
    public StudentEnrollmentResponse getMyEnrollment(Authentication authentication) {
        AuthResponse student = requireRole(authentication, STUDENT_ROLE);
        return classManagementService.getMyEnrollment(student.userId());
    }

    private AuthResponse requireRole(Authentication authentication, String expectedRole) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof AuthResponse user)
                || user.userId() == null
                || user.userId() <= 0) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }
        if (!expectedRole.equals(user.role())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "This operation requires the " + expectedRole + " role.");
        }
        return user;
    }
}
