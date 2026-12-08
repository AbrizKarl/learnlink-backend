package com.it342g02.twobyte.learnlink.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.it342g02.twobyte.learnlink.dto.TopicRequest;
import com.it342g02.twobyte.learnlink.dto.TopicResponse;
import com.it342g02.twobyte.learnlink.entity.ClassEnrollmentEntity;
import com.it342g02.twobyte.learnlink.entity.ClassSectionEntity;
import com.it342g02.twobyte.learnlink.entity.ClassSubjectEntity;
import com.it342g02.twobyte.learnlink.entity.SubjectEntity;
import com.it342g02.twobyte.learnlink.entity.TopicEntity;
import com.it342g02.twobyte.learnlink.entity.UserEntity;
import com.it342g02.twobyte.learnlink.repository.ClassEnrollmentRepository;
import com.it342g02.twobyte.learnlink.repository.ClassSubjectRepository;
import com.it342g02.twobyte.learnlink.repository.SubjectRepository;
import com.it342g02.twobyte.learnlink.repository.TopicRepository;
import com.it342g02.twobyte.learnlink.repository.UserRepository;

class TopicServiceTest {

    private final TopicRepository topicRepository = mock(TopicRepository.class);
    private final SubjectRepository subjectRepository = mock(SubjectRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final ClassEnrollmentRepository classEnrollmentRepository = mock(ClassEnrollmentRepository.class);
    private final ClassSubjectRepository classSubjectRepository = mock(ClassSubjectRepository.class);
    private final TopicService service = new TopicService(
            topicRepository,
            subjectRepository,
            userRepository,
            classEnrollmentRepository,
            classSubjectRepository);

    @Test
    void teacherCanCreateTopicOnlyUnderTheirSubject() {
        UserEntity teacher = user(11L, "Teacher");
        SubjectEntity subject = subject(4, 11);
        when(userRepository.findById(11L)).thenReturn(Optional.of(teacher));
        when(subjectRepository.findById(4)).thenReturn(Optional.of(subject));
        when(topicRepository.save(any(TopicEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TopicResponse response = service.postTopic(
                new TopicRequest(4, " Cause and Effect ", " Lesson text "), 11L);

        org.mockito.ArgumentCaptor<TopicEntity> captor =
                org.mockito.ArgumentCaptor.forClass(TopicEntity.class);
        verify(topicRepository).save(captor.capture());
        assertEquals(4, captor.getValue().getSubjectId());
        assertEquals("Cause and Effect", response.title());
        assertEquals("Lesson text", response.lessonContent());
    }

    @Test
    void teacherCannotCreateTopicUnderAnotherTeachersSubject() {
        UserEntity teacher = user(21L, "Teacher");
        SubjectEntity subject = subject(5, 22);
        when(userRepository.findById(21L)).thenReturn(Optional.of(teacher));
        when(subjectRepository.findById(5)).thenReturn(Optional.of(subject));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.postTopic(new TopicRequest(5, "Lesson", "Text"), 21L));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(topicRepository, never()).save(any(TopicEntity.class));
    }

    @Test
    void studentSeesTopicsOnlyFromSubjectsAssignedToTheirClass() {
        UserEntity student = user(31L, "Student");
        ClassEnrollmentEntity enrollment = mock(ClassEnrollmentEntity.class);
        ClassSectionEntity classSection = mock(ClassSectionEntity.class);
        ClassSubjectEntity assignment = mock(ClassSubjectEntity.class);
        SubjectEntity assignedSubject = subject(6, 12);
        TopicEntity topic = topic(71, 6, "Lesson for class");
        when(userRepository.findById(31L)).thenReturn(Optional.of(student));
        when(classEnrollmentRepository.findByStudent_UserId(31L)).thenReturn(Optional.of(enrollment));
        when(enrollment.getClassSection()).thenReturn(classSection);
        when(classSection.getClassId()).thenReturn(41L);
        when(classSubjectRepository.findAllByClassSection_ClassId(41L)).thenReturn(List.of(assignment));
        when(assignment.getSubject()).thenReturn(assignedSubject);
        when(topicRepository.findAllBySubjectIdIn(List.of(6))).thenReturn(List.of(topic));

        List<TopicResponse> result = service.getAllTopics(31L);

        assertEquals(1, result.size());
        assertEquals(71, result.get(0).topicId());
        assertEquals("Lesson for class", result.get(0).title());
        verify(topicRepository).findAllBySubjectIdIn(List.of(6));
    }

    @Test
    void studentWithoutEnrollmentGetsNoTopics() {
        UserEntity student = user(51L, "Student");
        when(userRepository.findById(51L)).thenReturn(Optional.of(student));
        when(classEnrollmentRepository.findByStudent_UserId(51L)).thenReturn(Optional.empty());

        List<TopicResponse> result = service.getAllTopics(51L);

        assertEquals(List.of(), result);
        verify(topicRepository, never()).findAllBySubjectIdIn(any());
    }

    @Test
    void teacherCannotUpdateAnotherTeachersTopic() {
        UserEntity teacher = user(61L, "Teacher");
        TopicEntity topic = topic(81, 8, "Private lesson");
        SubjectEntity subject = subject(8, 62);
        when(userRepository.findById(61L)).thenReturn(Optional.of(teacher));
        when(topicRepository.findById(81)).thenReturn(Optional.of(topic));
        when(subjectRepository.findById(8)).thenReturn(Optional.of(subject));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.putTopic(81, new TopicRequest(8, "Changed", "Changed content"), 61L));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(topicRepository, never()).save(any(TopicEntity.class));
    }

    private UserEntity user(Long userId, String role) {
        UserEntity user = mock(UserEntity.class);
        when(user.getUserId()).thenReturn(userId);
        when(user.getRole()).thenReturn(role);
        return user;
    }

    private SubjectEntity subject(int subjectId, int teacherId) {
        SubjectEntity subject = mock(SubjectEntity.class);
        when(subject.getSubjectId()).thenReturn(subjectId);
        when(subject.getTeacherId()).thenReturn(teacherId);
        return subject;
    }

    private TopicEntity topic(int topicId, int subjectId, String title) {
        TopicEntity topic = mock(TopicEntity.class);
        when(topic.getTopicId()).thenReturn(topicId);
        when(topic.getSubjectId()).thenReturn(subjectId);
        when(topic.getTitle()).thenReturn(title);
        when(topic.getLessonContent()).thenReturn("Content");
        return topic;
    }
}
