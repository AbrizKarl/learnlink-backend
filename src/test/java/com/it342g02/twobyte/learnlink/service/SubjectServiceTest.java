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

import com.it342g02.twobyte.learnlink.dto.SubjectRequest;
import com.it342g02.twobyte.learnlink.dto.SubjectResponse;
import com.it342g02.twobyte.learnlink.entity.ClassEnrollmentEntity;
import com.it342g02.twobyte.learnlink.entity.ClassSectionEntity;
import com.it342g02.twobyte.learnlink.entity.ClassSubjectEntity;
import com.it342g02.twobyte.learnlink.entity.SubjectEntity;
import com.it342g02.twobyte.learnlink.entity.UserEntity;
import com.it342g02.twobyte.learnlink.repository.ClassEnrollmentRepository;
import com.it342g02.twobyte.learnlink.repository.ClassSubjectRepository;
import com.it342g02.twobyte.learnlink.repository.SubjectRepository;
import com.it342g02.twobyte.learnlink.repository.UserRepository;

class SubjectServiceTest {

    private final SubjectRepository subjectRepository = mock(SubjectRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final ClassEnrollmentRepository classEnrollmentRepository = mock(ClassEnrollmentRepository.class);
    private final ClassSubjectRepository classSubjectRepository = mock(ClassSubjectRepository.class);
    private final SubjectService service = new SubjectService(
            subjectRepository,
            userRepository,
            classEnrollmentRepository,
            classSubjectRepository);

    @Test
    void postSubjectDerivesOwnerFromAuthenticatedTeacher() {
        UserEntity teacher = user(11L, "Teacher");
        when(userRepository.findById(11L)).thenReturn(Optional.of(teacher));
        when(subjectRepository.save(any(SubjectEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        SubjectResponse response = service.postSubject(new SubjectRequest(" English ", 6), 11L);

        org.mockito.ArgumentCaptor<SubjectEntity> captor =
                org.mockito.ArgumentCaptor.forClass(SubjectEntity.class);
        verify(subjectRepository).save(captor.capture());
        assertEquals(11, captor.getValue().getTeacherId());
        assertEquals("English", response.name());
        assertEquals(6, response.gradeLevel());
    }

    @Test
    void postSubjectRejectsLongTeacherIdThatCannotFitLegacyColumn() {
        Long teacherId = (long) Integer.MAX_VALUE + 1;
        UserEntity teacher = user(teacherId, "Teacher");
        when(userRepository.findById(teacherId)).thenReturn(Optional.of(teacher));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.postSubject(new SubjectRequest("English", 6), teacherId));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(subjectRepository, never()).save(any(SubjectEntity.class));
    }

    @Test
    void studentGetsOnlySubjectsAssignedToTheirEnrolledClass() {
        UserEntity student = user(21L, "Student");
        ClassEnrollmentEntity enrollment = mock(ClassEnrollmentEntity.class);
        ClassSectionEntity classSection = mock(ClassSectionEntity.class);
        SubjectEntity assignedSubject = subject(4, 11, "English");
        ClassSubjectEntity assignment = mock(ClassSubjectEntity.class);
        when(userRepository.findById(21L)).thenReturn(Optional.of(student));
        when(classEnrollmentRepository.findByStudent_UserId(21L)).thenReturn(Optional.of(enrollment));
        when(enrollment.getClassSection()).thenReturn(classSection);
        when(classSection.getClassId()).thenReturn(31L);
        when(classSubjectRepository.findAllByClassSection_ClassId(31L)).thenReturn(List.of(assignment));
        when(assignment.getSubject()).thenReturn(assignedSubject);

        List<SubjectResponse> result = service.getAllSubjects(21L);

        assertEquals(1, result.size());
        assertEquals(4, result.get(0).subjectId());
        assertEquals("English", result.get(0).name());
    }

    @Test
    void teacherCannotUpdateAnotherTeachersSubject() {
        UserEntity teacher = user(41L, "Teacher");
        SubjectEntity subject = subject(9, 42, "Science");
        when(userRepository.findById(41L)).thenReturn(Optional.of(teacher));
        when(subjectRepository.findById(9)).thenReturn(Optional.of(subject));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.putSubject(9, new SubjectRequest("Math", 6), 41L));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(subjectRepository, never()).save(any(SubjectEntity.class));
    }

    @Test
    void studentCannotCreateSubject() {
        UserEntity student = user(51L, "Student");
        when(userRepository.findById(51L)).thenReturn(Optional.of(student));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.postSubject(new SubjectRequest("English", 6), 51L));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(subjectRepository, never()).save(any(SubjectEntity.class));
    }

    private UserEntity user(Long userId, String role) {
        UserEntity user = mock(UserEntity.class);
        when(user.getUserId()).thenReturn(userId);
        when(user.getRole()).thenReturn(role);
        return user;
    }

    private SubjectEntity subject(int subjectId, int teacherId, String name) {
        SubjectEntity subject = mock(SubjectEntity.class);
        when(subject.getSubjectId()).thenReturn(subjectId);
        when(subject.getTeacherId()).thenReturn(teacherId);
        when(subject.getName()).thenReturn(name);
        when(subject.getGradeLevel()).thenReturn(6);
        return subject;
    }
}
