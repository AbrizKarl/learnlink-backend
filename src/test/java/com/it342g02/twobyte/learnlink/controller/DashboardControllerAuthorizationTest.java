package com.it342g02.twobyte.learnlink.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.it342g02.twobyte.learnlink.dto.AuthResponse;
import com.it342g02.twobyte.learnlink.service.StudentDashboardService;
import com.it342g02.twobyte.learnlink.service.TeacherDashboardService;

class DashboardControllerAuthorizationTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                new StudentDashboardController(mock(StudentDashboardService.class)),
                new TeacherDashboardController(mock(TeacherDashboardService.class)))
                .build();
    }

    @Test
    void dashboardEndpointsRejectMissingAuthentication() throws Exception {
        mockMvc.perform(get("/student/api/dashboard"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/class/api/5/performance"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void dashboardEndpointsRejectTheWrongRole() throws Exception {
        Authentication student = new UsernamePasswordAuthenticationToken(
                new AuthResponse(2L, "Student", "student@example.com", "Student"),
                null,
                java.util.List.of());
        Authentication teacher = new UsernamePasswordAuthenticationToken(
                new AuthResponse(3L, "Teacher", "teacher@example.com", "Teacher"),
                null,
                java.util.List.of());

        mockMvc.perform(get("/class/api/5/performance").principal(student))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/student/api/dashboard").principal(teacher))
                .andExpect(status().isForbidden());
    }
}
