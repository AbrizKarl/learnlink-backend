package com.it342g02.twobyte.learnlink.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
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

import com.it342g02.twobyte.learnlink.dto.TeacherClassPerformanceResponse;
import com.it342g02.twobyte.learnlink.entity.ClassEnrollmentEntity;
import com.it342g02.twobyte.learnlink.entity.ClassSectionEntity;
import com.it342g02.twobyte.learnlink.entity.ClassSubjectEntity;
import com.it342g02.twobyte.learnlink.entity.LessonProgressEntity;
import com.it342g02.twobyte.learnlink.entity.QuizAttemptEntity;
import com.it342g02.twobyte.learnlink.entity.QuizEntity;
import com.it342g02.twobyte.learnlink.entity.SubjectEntity;
import com.it342g02.twobyte.learnlink.entity.TopicEntity;
import com.it342g02.twobyte.learnlink.entity.UserEntity;
import com.it342g02.twobyte.learnlink.repository.ClassEnrollmentRepository;
import com.it342g02.twobyte.learnlink.repository.ClassSectionRepository;
import com.it342g02.twobyte.learnlink.repository.ClassSubjectRepository;
import com.it342g02.twobyte.learnlink.repository.LessonProgressRepository;
import com.it342g02.twobyte.learnlink.repository.QuizAttemptRepository;
import com.it342g02.twobyte.learnlink.repository.QuizRepository;
import com.it342g02.twobyte.learnlink.repository.TopicRepository;
import com.it342g02.twobyte.learnlink.repository.UserRepository;

class TeacherDashboardServiceTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final ClassSectionRepository classSectionRepository = mock(ClassSectionRepository.class);
    private final ClassEnrollmentRepository classEnrollmentRepository = mock(ClassEnrollmentRepository.class);
    private final ClassSubjectRepository classSubjectRepository = mock(ClassSubjectRepository.class);
    private final TopicRepository topicRepository = mock(TopicRepository.class);
    private final LessonProgressRepository lessonProgressRepository = mock(LessonProgressRepository.class);
    private final QuizRepository quizRepository = mock(QuizRepository.class);
    private final QuizAttemptRepository quizAttemptRepository = mock(QuizAttemptRepository.class);
    private final TeacherDashboardService service = new TeacherDashboardService(
            userRepository,
            classSectionRepository,
            classEnrollmentRepository,
            classSubjectRepository,
            topicRepository,
            lessonProgressRepository,
            quizRepository,
            quizAttemptRepository);

    @Test
    void teacherCannotReadAnotherTeachersClass() {
        UserEntity teacher = user(21L, "Teacher");
        ClassSectionEntity classSection = mock(ClassSectionEntity.class);
        UserEntity otherTeacher = user(22L, "Teacher");
        when(userRepository.findById(21L)).thenReturn(Optional.of(teacher));
        when(classSectionRepository.findById(41L)).thenReturn(Optional.of(classSection));
        when(classSection.getTeacher()).thenReturn(otherTeacher);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getClassPerformance(41L, 21L));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
    }

    @Test
    void performanceUsesKnownAttemptTotalsAndLeavesEmptyRatesUnknown() {
        UserEntity teacher = user(21L, "Teacher");
        UserEntity student = user(31L, "Student");
        ClassSectionEntity classSection = mock(ClassSectionEntity.class);
        ClassEnrollmentEntity enrollment = mock(ClassEnrollmentEntity.class);
        ClassSubjectEntity assignment = mock(ClassSubjectEntity.class);
        SubjectEntity subject = mock(SubjectEntity.class);
        TopicEntity topic = mock(TopicEntity.class);
        LessonProgressEntity progress = mock(LessonProgressEntity.class);
        QuizEntity quiz = mock(QuizEntity.class);
        when(userRepository.findById(21L)).thenReturn(Optional.of(teacher));
        when(classSectionRepository.findById(41L)).thenReturn(Optional.of(classSection));
        when(classSection.getTeacher()).thenReturn(teacher);
        when(classSection.getClassId()).thenReturn(41L);
        when(classSection.getGradeLevel()).thenReturn(6);
        when(classSection.getSectionName()).thenReturn("6-A");
        when(classEnrollmentRepository.findAllByClassSection_ClassId(41L)).thenReturn(List.of(enrollment));
        when(enrollment.getStudent()).thenReturn(student);
        when(classSubjectRepository.findAllByClassSection_ClassId(41L)).thenReturn(List.of(assignment));
        when(assignment.getSubject()).thenReturn(subject);
        when(subject.getSubjectId()).thenReturn(51);
        when(topicRepository.findAllBySubjectIdIn(Set.of(51))).thenReturn(List.of(topic));
        when(topic.getTopicId()).thenReturn(61);
        when(lessonProgressRepository.findAllByTopic_TopicIdIn(Set.of(61))).thenReturn(List.of(progress));
        when(progress.getStudent()).thenReturn(student);
        when(progress.getTopic()).thenReturn(topic);
        when(quizRepository.findAllByTopicIdIn(Set.of(61))).thenReturn(List.of(quiz));
        when(quiz.getQuizId()).thenReturn(71);
        when(quiz.getTitle()).thenReturn("Cause and Effect");
        QuizAttemptEntity validAttempt = new QuizAttemptEntity(31, 71, 3, LocalDate.now(), 4);
        QuizAttemptEntity legacyAttempt = new QuizAttemptEntity(31, 71, 2, LocalDate.now(), null);
        when(quizAttemptRepository.findAllByStudentIdInAndQuizIdInOrderByDateTakenDesc(
                Set.of(31), Set.of(71)))
                .thenReturn(List.of(validAttempt, legacyAttempt));

        TeacherClassPerformanceResponse result = service.getClassPerformance(41L, 21L);

        assertEquals(1, result.studentCount());
        assertEquals(1, result.totalLessons());
        assertEquals(1, result.completedLessons());
        assertEquals(100, result.lessonCompletionPercentage());
        assertEquals(1, result.gradedAttemptCount());
        assertEquals(75, result.averageQuizPercentage());
        assertEquals(75, result.quizPerformance().get(0).averagePercentage());
        assertEquals(1, result.quizPerformance().get(0).gradedAttemptCount());
    }

    @Test
    void noStudentsOrLessonsProducesUnknownRatesRatherThanFakeZeroes() {
        UserEntity teacher = user(21L, "Teacher");
        ClassSectionEntity classSection = mock(ClassSectionEntity.class);
        when(userRepository.findById(21L)).thenReturn(Optional.of(teacher));
        when(classSectionRepository.findById(41L)).thenReturn(Optional.of(classSection));
        when(classSection.getTeacher()).thenReturn(teacher);
        when(classSection.getClassId()).thenReturn(41L);
        when(classSection.getGradeLevel()).thenReturn(6);
        when(classSection.getSectionName()).thenReturn("6-A");
        when(classEnrollmentRepository.findAllByClassSection_ClassId(41L)).thenReturn(List.of());
        when(classSubjectRepository.findAllByClassSection_ClassId(41L)).thenReturn(List.of());

        TeacherClassPerformanceResponse result = service.getClassPerformance(41L, 21L);

        assertEquals(0, result.studentCount());
        assertEquals(0, result.totalLessons());
        assertNull(result.lessonCompletionPercentage());
        assertNull(result.averageQuizPercentage());
        assertEquals(List.of(), result.quizPerformance());
    }

    private UserEntity user(Long userId, String role) {
        UserEntity user = mock(UserEntity.class);
        when(user.getUserId()).thenReturn(userId);
        when(user.getRole()).thenReturn(role);
        return user;
    }
}
