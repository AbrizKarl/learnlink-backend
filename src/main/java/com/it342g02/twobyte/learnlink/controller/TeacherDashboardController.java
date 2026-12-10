package com.it342g02.twobyte.learnlink.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import com.it342g02.twobyte.learnlink.dto.AvailableStudentResponse;

import com.it342g02.twobyte.learnlink.dto.AuthResponse;
import com.it342g02.twobyte.learnlink.dto.ClassStudentResponse;
import com.it342g02.twobyte.learnlink.dto.ClassSubjectResponse;
import com.it342g02.twobyte.learnlink.dto.TeacherClassPerformanceResponse;
import com.it342g02.twobyte.learnlink.service.TeacherDashboardService;

@RestController
@RequestMapping("/class/api")
public class TeacherDashboardController {

    private final TeacherDashboardService teacherDashboardService;

    public TeacherDashboardController(TeacherDashboardService teacherDashboardService) {
        this.teacherDashboardService = teacherDashboardService;
    }

    @GetMapping("/{classId}/students")
    public List<ClassStudentResponse> getClassStudents(
            @PathVariable Long classId,
            Authentication authentication) {
        AuthResponse teacher = requireTeacher(authentication);
        return teacherDashboardService.getClassStudents(classId, teacher.userId());
    }
@GetMapping("/available-students")
public List<AvailableStudentResponse> getAvailableStudents(
        Authentication authentication) {
    AuthResponse teacher = requireTeacher(authentication);
    return teacherDashboardService.getAvailableStudents(teacher.userId());
}
    @GetMapping("/{classId}/subjects")
    public List<ClassSubjectResponse> getClassSubjects(
            @PathVariable Long classId,
            Authentication authentication) {
        AuthResponse teacher = requireTeacher(authentication);
        return teacherDashboardService.getClassSubjects(classId, teacher.userId());
    }

    @GetMapping("/{classId}/performance")
    public TeacherClassPerformanceResponse getClassPerformance(
            @PathVariable Long classId,
            Authentication authentication) {
        AuthResponse teacher = requireTeacher(authentication);
        return teacherDashboardService.getClassPerformance(classId, teacher.userId());
    }

    private AuthResponse requireTeacher(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof AuthResponse user)
                || user.userId() == null
                || user.userId() <= 0) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }
        if (!"Teacher".equals(user.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only teachers can view class information.");
        }
        return user;
    }
}
