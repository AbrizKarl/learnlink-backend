package com.it342g02.twobyte.learnlink.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.it342g02.twobyte.learnlink.dto.LessonProgressResponse;
import com.it342g02.twobyte.learnlink.entity.ClassEnrollmentEntity;
import com.it342g02.twobyte.learnlink.entity.ClassSectionEntity;
import com.it342g02.twobyte.learnlink.entity.ClassSubjectEntity;
import com.it342g02.twobyte.learnlink.entity.LessonProgressEntity;
import com.it342g02.twobyte.learnlink.entity.SubjectEntity;
import com.it342g02.twobyte.learnlink.entity.TopicEntity;
import com.it342g02.twobyte.learnlink.entity.UserEntity;
import com.it342g02.twobyte.learnlink.repository.ClassEnrollmentRepository;
import com.it342g02.twobyte.learnlink.repository.ClassSubjectRepository;
import com.it342g02.twobyte.learnlink.repository.LessonProgressRepository;
import com.it342g02.twobyte.learnlink.repository.TopicRepository;
import com.it342g02.twobyte.learnlink.repository.UserRepository;

class LessonProgressServiceTest {

    private final LessonProgressRepository lessonProgressRepository = mock(LessonProgressRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final TopicRepository topicRepository = mock(TopicRepository.class);
    private final ClassEnrollmentRepository classEnrollmentRepository = mock(ClassEnrollmentRepository.class);
    private final ClassSubjectRepository classSubjectRepository = mock(ClassSubjectRepository.class);
    private final LessonProgressService service = new LessonProgressService(
            lessonProgressRepository,
            userRepository,
            topicRepository,
            classEnrollmentRepository,
            classSubjectRepository);

    @Test
    void studentCanCompleteLessonAssignedToTheirClass() {
        UserEntity student = user(11L, "Student");
        TopicEntity topic = topic(7, 4);
        ClassEnrollmentEntity enrollment = enrollment(21L);
        ClassSubjectEntity assignment = mock(ClassSubjectEntity.class);
        SubjectEntity subject = subject(4);
        when(userRepository.findById(11L)).thenReturn(Optional.of(student));
        when(topicRepository.findById(7)).thenReturn(Optional.of(topic));
        when(classEnrollmentRepository.findByStudent_UserId(11L)).thenReturn(Optional.of(enrollment));
        when(classSubjectRepository.findAllByClassSection_ClassId(21L)).thenReturn(List.of(assignment));
        when(assignment.getSubject()).thenReturn(subject);
        when(lessonProgressRepository.findByStudent_UserIdAndTopic_TopicId(11L, 7))
                .thenReturn(Optional.empty());
        when(lessonProgressRepository.saveAndFlush(any(LessonProgressEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LessonProgressResponse response = service.markTopicCompleted(11L, 7);

        assertEquals(7, response.topicId());
        org.junit.jupiter.api.Assertions.assertTrue(response.completed());
        org.junit.jupiter.api.Assertions.assertNotNull(response.completedAt());
        verify(lessonProgressRepository).saveAndFlush(any(LessonProgressEntity.class));
    }

    @Test
    void repeatedCompletionIsIdempotent() {
        UserEntity student = user(31L, "Student");
        TopicEntity topic = topic(8, 5);
        ClassEnrollmentEntity enrollment = enrollment(22L);
        ClassSubjectEntity assignment = mock(ClassSubjectEntity.class);
        SubjectEntity subject = subject(5);
        when(userRepository.findById(31L)).thenReturn(Optional.of(student));
        when(topicRepository.findById(8)).thenReturn(Optional.of(topic));
        when(classEnrollmentRepository.findByStudent_UserId(31L)).thenReturn(Optional.of(enrollment));
        when(classSubjectRepository.findAllByClassSection_ClassId(22L)).thenReturn(List.of(assignment));
        when(assignment.getSubject()).thenReturn(subject);
        LessonProgressEntity existing = new LessonProgressEntity(student, topic, Instant.parse("2026-01-01T00:00:00Z"));
        when(lessonProgressRepository.findByStudent_UserIdAndTopic_TopicId(31L, 8))
                .thenReturn(Optional.of(existing));

        LessonProgressResponse response = service.markTopicCompleted(31L, 8);

        assertEquals(existing.getCompletedAt(), response.completedAt());
        verify(lessonProgressRepository, never()).saveAndFlush(any(LessonProgressEntity.class));
    }

    @Test
    void teacherCannotUpdateStudentProgress() {
        UserEntity teacher = user(41L, "Teacher");
        when(userRepository.findById(41L)).thenReturn(Optional.of(teacher));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.markTopicCompleted(41L, 9));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(topicRepository, never()).findById(9);
    }

    @Test
    void studentCannotCompleteLessonNotAssignedToTheirClass() {
        UserEntity student = user(51L, "Student");
        TopicEntity topic = topic(10, 6);
        when(userRepository.findById(51L)).thenReturn(Optional.of(student));
        when(topicRepository.findById(10)).thenReturn(Optional.of(topic));
        ClassEnrollmentEntity enrollment = enrollment(23L);
        when(classEnrollmentRepository.findByStudent_UserId(51L)).thenReturn(Optional.of(enrollment));
        when(classSubjectRepository.findAllByClassSection_ClassId(23L)).thenReturn(List.of());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.markTopicCompleted(51L, 10));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(lessonProgressRepository, never()).saveAndFlush(any(LessonProgressEntity.class));
    }

    @Test
    void studentWithoutEnrollmentCannotMarkLessonComplete() {
        UserEntity student = user(61L, "Student");
        TopicEntity topic = topic(11, 6);
        when(userRepository.findById(61L)).thenReturn(Optional.of(student));
        when(topicRepository.findById(11)).thenReturn(Optional.of(topic));
        when(classEnrollmentRepository.findByStudent_UserId(61L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.markTopicCompleted(61L, 11));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(lessonProgressRepository, never()).saveAndFlush(any(LessonProgressEntity.class));
    }

    private UserEntity user(Long userId, String role) {
        UserEntity user = mock(UserEntity.class);
        when(user.getUserId()).thenReturn(userId);
        when(user.getRole()).thenReturn(role);
        return user;
    }

    private TopicEntity topic(int topicId, int subjectId) {
        TopicEntity topic = mock(TopicEntity.class);
        when(topic.getTopicId()).thenReturn(topicId);
        when(topic.getSubjectId()).thenReturn(subjectId);
        return topic;
    }

    private SubjectEntity subject(int subjectId) {
        SubjectEntity subject = mock(SubjectEntity.class);
        when(subject.getSubjectId()).thenReturn(subjectId);
        return subject;
    }

    private ClassEnrollmentEntity enrollment(Long classId) {
        ClassEnrollmentEntity enrollment = mock(ClassEnrollmentEntity.class);
        ClassSectionEntity classSection = mock(ClassSectionEntity.class);
        when(enrollment.getClassSection()).thenReturn(classSection);
        when(classSection.getClassId()).thenReturn(classId);
        return enrollment;
    }
}
