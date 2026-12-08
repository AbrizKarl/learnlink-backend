package com.it342g02.twobyte.learnlink.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import com.it342g02.twobyte.learnlink.dto.AssignSubjectRequest;
import com.it342g02.twobyte.learnlink.dto.AuthResponse;
import com.it342g02.twobyte.learnlink.dto.ClassResponse;
import com.it342g02.twobyte.learnlink.dto.ClassSubjectResponse;
import com.it342g02.twobyte.learnlink.dto.CreateClassRequest;
import com.it342g02.twobyte.learnlink.dto.EnrollStudentRequest;
import com.it342g02.twobyte.learnlink.dto.StudentEnrollmentResponse;
import com.it342g02.twobyte.learnlink.service.ClassManagementService;

class ClassManagementControllerTest {

    private final ClassManagementService classManagementService = mock(ClassManagementService.class);
    private final ClassManagementController controller =
            new ClassManagementController(classManagementService);
    private LocalValidatorFactoryBean validator;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setValidator(validator)
                .build();
    }

    @AfterEach
    void tearDown() {
        validator.destroy();
    }

    @Test
    void authenticatedTeacherCanCreateClass() throws Exception {
        ClassResponse response = new ClassResponse(8L, 6, "6-A", 21L, "Teacher One");
        when(classManagementService.createClass(new CreateClassRequest(6, "6-A"), 21L))
                .thenReturn(response);

        mockMvc.perform(post("/class/api/create")
                        .principal(authentication(user(21L, "Teacher"), "ROLE_TEACHER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"gradeLevel":6,"sectionName":"6-A"}
                                """))
                .andExpect(status().isCreated());

        verify(classManagementService).createClass(new CreateClassRequest(6, "6-A"), 21L);
    }

    @Test
    void authenticatedTeacherCanReadOnlyTheirClassList() throws Exception {
        when(classManagementService.getTeacherClasses(31L)).thenReturn(List.of());

        mockMvc.perform(get("/class/api/my-classes")
                        .principal(authentication(user(31L, "Teacher"), "ROLE_TEACHER")))
                .andExpect(status().isOk());

        verify(classManagementService).getTeacherClasses(31L);
    }

    @Test
    void authenticatedTeacherCanAssignSubject() throws Exception {
        when(classManagementService.assignSubject(12L, new AssignSubjectRequest(4), 41L))
                .thenReturn(new ClassSubjectResponse(4, "English"));

        mockMvc.perform(post("/class/api/12/subjects")
                        .principal(authentication(user(41L, "Teacher"), "ROLE_TEACHER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"subjectId":4}
                                """))
                .andExpect(status().isCreated());

        verify(classManagementService).assignSubject(12L, new AssignSubjectRequest(4), 41L);
    }

    @Test
    void authenticatedTeacherCanEnrollTargetStudent() throws Exception {
        when(classManagementService.enrollStudent(15L, new EnrollStudentRequest(52L), 51L))
                .thenReturn(new StudentEnrollmentResponse(52L, "Student One", 15L, 6, "6-A"));

        mockMvc.perform(post("/class/api/15/enrollments")
                        .principal(authentication(user(51L, "Teacher"), "ROLE_TEACHER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"studentId":52}
                                """))
                .andExpect(status().isCreated());

        verify(classManagementService).enrollStudent(15L, new EnrollStudentRequest(52L), 51L);
    }

    @Test
    void authenticatedStudentCanReadTheirEnrollment() throws Exception {
        when(classManagementService.getMyEnrollment(61L))
                .thenReturn(new StudentEnrollmentResponse(61L, "Student One", 16L, 6, "6-A"));

        mockMvc.perform(get("/class/api/my-enrollment")
                        .principal(authentication(user(61L, "Student"), "ROLE_STUDENT")))
                .andExpect(status().isOk());

        verify(classManagementService).getMyEnrollment(61L);
    }

    @Test
    void studentCannotCreateTeacherClass() throws Exception {
        mockMvc.perform(post("/class/api/create")
                        .principal(authentication(user(71L, "Student"), "ROLE_STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"gradeLevel":6,"sectionName":"6-A"}
                                """))
                .andExpect(status().isForbidden());

        verify(classManagementService, never()).createClass(any(CreateClassRequest.class), any());
    }

    @Test
    void rejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/class/api/my-classes"))
                .andExpect(status().isUnauthorized());

        verify(classManagementService, never()).getTeacherClasses(any());
    }

    @Test
    void rejectsAuthenticatedPrincipalThatIsNotAuthResponse() throws Exception {
        Authentication invalidPrincipal = new UsernamePasswordAuthenticationToken(
                "unexpected-principal",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_TEACHER")));

        mockMvc.perform(get("/class/api/my-classes").principal(invalidPrincipal))
                .andExpect(status().isUnauthorized());

        verify(classManagementService, never()).getTeacherClasses(any());
    }

    @Test
    void validatesRequestDtoBeforeCallingService() throws Exception {
        mockMvc.perform(post("/class/api/create")
                        .principal(authentication(user(81L, "Teacher"), "ROLE_TEACHER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"gradeLevel":0,"sectionName":" "}
                                """))
                .andExpect(status().isBadRequest());

        verify(classManagementService, never()).createClass(any(CreateClassRequest.class), eq(81L));
    }

    private AuthResponse user(Long userId, String role) {
        return new AuthResponse(userId, "User " + userId, "user" + userId + "@example.com", role);
    }

    private Authentication authentication(AuthResponse user, String authority) {
        return new UsernamePasswordAuthenticationToken(
                user,
                null,
                List.of(new SimpleGrantedAuthority(authority)));
    }
}
