package com.it342g02.twobyte.learnlink.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.it342g02.twobyte.learnlink.dto.StudentDashboardResponse;
import com.it342g02.twobyte.learnlink.entity.UserEntity;
import com.it342g02.twobyte.learnlink.repository.ClassEnrollmentRepository;
import com.it342g02.twobyte.learnlink.repository.ClassSubjectRepository;
import com.it342g02.twobyte.learnlink.repository.LessonProgressRepository;
import com.it342g02.twobyte.learnlink.repository.QuizAttemptRepository;
import com.it342g02.twobyte.learnlink.repository.QuizRepository;
import com.it342g02.twobyte.learnlink.repository.TopicRepository;
import com.it342g02.twobyte.learnlink.repository.UserRepository;

class StudentDashboardServiceTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final ClassEnrollmentRepository classEnrollmentRepository = mock(ClassEnrollmentRepository.class);
    private final ClassSubjectRepository classSubjectRepository = mock(ClassSubjectRepository.class);
    private final TopicRepository topicRepository = mock(TopicRepository.class);
    private final LessonProgressRepository lessonProgressRepository = mock(LessonProgressRepository.class);
    private final QuizRepository quizRepository = mock(QuizRepository.class);
    private final QuizAttemptRepository quizAttemptRepository = mock(QuizAttemptRepository.class);
    private final StudentDashboardService service = new StudentDashboardService(
            userRepository,
            classEnrollmentRepository,
            classSubjectRepository,
            topicRepository,
            lessonProgressRepository,
            quizRepository,
            quizAttemptRepository);

    @Test
    void unenrolledStudentGetsAnExplicitEmptyDashboard() {
        UserEntity student = user(11L, "Student");
        when(userRepository.findById(11L)).thenReturn(Optional.of(student));
        when(classEnrollmentRepository.findByStudent_UserId(11L)).thenReturn(Optional.empty());

        StudentDashboardResponse result = service.getDashboard(11L);

        assertNull(result.enrollment());
        assertEquals(0, result.totalLessons());
        assertEquals(0, result.completedLessons());
        assertNull(result.lessonCompletionPercentage());
        assertEquals(List.of(), result.lessons());
        assertEquals(List.of(), result.quizAttempts());
    }

    @Test
    void nonStudentCannotRetrieveStudentDashboard() {
        UserEntity teacher = user(12L, "Teacher");
        when(userRepository.findById(12L)).thenReturn(Optional.of(teacher));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getDashboard(12L));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
    }

    private UserEntity user(Long userId, String role) {
        UserEntity user = mock(UserEntity.class);
        when(user.getUserId()).thenReturn(userId);
        when(user.getRole()).thenReturn(role);
        return user;
    }
}
