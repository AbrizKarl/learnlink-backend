package com.it342g02.twobyte.learnlink.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.it342g02.twobyte.learnlink.dto.QuizAttemptResponse;
import com.it342g02.twobyte.learnlink.entity.ClassEnrollmentEntity;
import com.it342g02.twobyte.learnlink.entity.ClassSectionEntity;
import com.it342g02.twobyte.learnlink.entity.QuizAttemptEntity;
import com.it342g02.twobyte.learnlink.entity.UserEntity;
import com.it342g02.twobyte.learnlink.repository.ClassEnrollmentRepository;
import com.it342g02.twobyte.learnlink.repository.ClassSectionRepository;
import com.it342g02.twobyte.learnlink.repository.QuizAttemptRepository;
import com.it342g02.twobyte.learnlink.repository.UserRepository;

class QuizAttemptServiceTest {

    private final QuizAttemptRepository quizAttemptRepository = mock(QuizAttemptRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final ClassSectionRepository classSectionRepository = mock(ClassSectionRepository.class);
    private final ClassEnrollmentRepository classEnrollmentRepository = mock(ClassEnrollmentRepository.class);
    private final QuizAttemptService service = new QuizAttemptService(
            quizAttemptRepository,
            userRepository,
            classSectionRepository,
            classEnrollmentRepository);

    @Test
    void studentAttemptReadIsScopedToCurrentStudent() {
        UserEntity student = user(11L, "Student");
        QuizAttemptEntity attempt = attempt(3, 11, 5, 4);
        when(userRepository.findById(11L)).thenReturn(Optional.of(student));
        when(quizAttemptRepository.findAllByStudentIdOrderByDateTakenDesc(11))
                .thenReturn(List.of(attempt));

        List<QuizAttemptResponse> result = service.getAttemptsForUser(11L);

        assertEquals(1, result.size());
        assertEquals(11, result.get(0).studentId());
        assertEquals(4, result.get(0).totalQuestions());
    }

    @Test
    void teacherAttemptReadIsLimitedToStudentsInOwnedClasses() {
        UserEntity teacher = user(21L, "Teacher");
        ClassSectionEntity classSection = mock(ClassSectionEntity.class);
        ClassEnrollmentEntity enrollment = mock(ClassEnrollmentEntity.class);
        UserEntity student = user(31L, "Student");
        QuizAttemptEntity attempt = attempt(7, 31, 8, 10);
        when(userRepository.findById(21L)).thenReturn(Optional.of(teacher));
        when(classSectionRepository.findAllByTeacher_UserId(21L)).thenReturn(List.of(classSection));
        when(classSection.getClassId()).thenReturn(41L);
        when(classEnrollmentRepository.findAllByClassSection_ClassId(41L)).thenReturn(List.of(enrollment));
        when(enrollment.getStudent()).thenReturn(student);
        when(quizAttemptRepository.findAllByStudentIdInOrderByDateTakenDesc(Set.of(31)))
                .thenReturn(List.of(attempt));

        List<QuizAttemptResponse> result = service.getAttemptsForUser(21L);

        assertEquals(1, result.size());
        assertEquals(31, result.get(0).studentId());
    }

    @Test
    void teacherWithoutClassesGetsEmptyAttemptList() {
        UserEntity teacher = user(51L, "Teacher");
        when(userRepository.findById(51L)).thenReturn(Optional.of(teacher));
        when(classSectionRepository.findAllByTeacher_UserId(51L)).thenReturn(List.of());

        assertEquals(List.of(), service.getAttemptsForUser(51L));
    }

    @Test
    void oversizedStudentIdIsRejectedWithoutNarrowing() {
        Long studentId = (long) Integer.MAX_VALUE + 1;
        UserEntity student = user(studentId, "Student");
        when(userRepository.findById(studentId)).thenReturn(Optional.of(student));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getAttemptsForUser(studentId));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
    }

    private UserEntity user(Long userId, String role) {
        UserEntity user = mock(UserEntity.class);
        when(user.getUserId()).thenReturn(userId);
        when(user.getRole()).thenReturn(role);
        return user;
    }

    private QuizAttemptEntity attempt(int attemptId, int studentId, int quizId, int totalQuestions) {
        QuizAttemptEntity attempt = mock(QuizAttemptEntity.class);
        when(attempt.getAttemptId()).thenReturn(attemptId);
        when(attempt.getStudentId()).thenReturn(studentId);
        when(attempt.getQuizId()).thenReturn(quizId);
        when(attempt.getScore()).thenReturn(3);
        when(attempt.getTotalQuestions()).thenReturn(totalQuestions);
        when(attempt.getDateTaken()).thenReturn(LocalDate.of(2026, 12, 8));
        return attempt;
    }
}
