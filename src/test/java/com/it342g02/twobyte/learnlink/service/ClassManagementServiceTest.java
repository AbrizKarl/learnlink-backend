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

import com.it342g02.twobyte.learnlink.dto.AssignSubjectRequest;
import com.it342g02.twobyte.learnlink.dto.ClassResponse;
import com.it342g02.twobyte.learnlink.dto.ClassSubjectResponse;
import com.it342g02.twobyte.learnlink.dto.CreateClassRequest;
import com.it342g02.twobyte.learnlink.dto.EnrollStudentRequest;
import com.it342g02.twobyte.learnlink.dto.StudentEnrollmentResponse;
import com.it342g02.twobyte.learnlink.entity.ClassEnrollmentEntity;
import com.it342g02.twobyte.learnlink.entity.ClassSectionEntity;
import com.it342g02.twobyte.learnlink.entity.ClassSubjectEntity;
import com.it342g02.twobyte.learnlink.entity.SubjectEntity;
import com.it342g02.twobyte.learnlink.entity.UserEntity;
import com.it342g02.twobyte.learnlink.repository.ClassEnrollmentRepository;
import com.it342g02.twobyte.learnlink.repository.ClassSectionRepository;
import com.it342g02.twobyte.learnlink.repository.ClassSubjectRepository;
import com.it342g02.twobyte.learnlink.repository.SubjectRepository;
import com.it342g02.twobyte.learnlink.repository.UserRepository;

class ClassManagementServiceTest {

    private final ClassSectionRepository classSectionRepository = mock(ClassSectionRepository.class);
    private final ClassSubjectRepository classSubjectRepository = mock(ClassSubjectRepository.class);
    private final ClassEnrollmentRepository classEnrollmentRepository = mock(ClassEnrollmentRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final SubjectRepository subjectRepository = mock(SubjectRepository.class);
    private final ClassManagementService service = new ClassManagementService(
            classSectionRepository,
            classSubjectRepository,
            classEnrollmentRepository,
            userRepository,
            subjectRepository);

    @Test
    void createClassRequiresTeacherRole() {
        UserEntity student = user(11L, "Student");
        when(userRepository.findById(11L)).thenReturn(Optional.of(student));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createClass(new CreateClassRequest(6, "6-A"), 11L));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(classSectionRepository, never()).save(any(ClassSectionEntity.class));
    }

    @Test
    void createClassPersistsAuthenticatedTeacherAndReturnsDto() {
        UserEntity teacher = user(21L, "Teacher");
        when(userRepository.findById(21L)).thenReturn(Optional.of(teacher));
        when(classSectionRepository.save(any(ClassSectionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ClassResponse response = service.createClass(new CreateClassRequest(6, " 6-A "), 21L);

        assertEquals(6, response.gradeLevel());
        assertEquals("6-A", response.sectionName());
        assertEquals(21L, response.teacherId());
        assertEquals("User 21", response.teacherName());
        verify(classSectionRepository).save(any(ClassSectionEntity.class));
    }

    @Test
    void createClassRejectsDuplicateGradeSixSectionAcrossTeachers() {
        UserEntity teacher = user(22L, "Teacher");
        when(userRepository.findById(22L)).thenReturn(Optional.of(teacher));
        when(classSectionRepository.existsByGradeLevelAndSectionNameIgnoreCase(6, "A"))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createClass(new CreateClassRequest(6, " A "), 22L));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(classSectionRepository, never()).save(any(ClassSectionEntity.class));
    }

    @Test
    void createClassAllowsSameSectionNameForAnotherGrade() {
        UserEntity teacher = user(23L, "Teacher");
        when(userRepository.findById(23L)).thenReturn(Optional.of(teacher));
        when(classSectionRepository.save(any(ClassSectionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ClassResponse response = service.createClass(new CreateClassRequest(7, "A"), 23L);

        assertEquals(7, response.gradeLevel());
        assertEquals("A", response.sectionName());
        verify(classSectionRepository, never())
                .existsByGradeLevelAndSectionNameIgnoreCase(6, "A");
        verify(classSectionRepository).save(any(ClassSectionEntity.class));
    }

    @Test
    void getTeacherClassesReturnsOnlyClassesForAuthenticatedTeacher() {
        UserEntity teacher = user(31L, "Teacher");
        ClassSectionEntity classSection = mock(ClassSectionEntity.class);
        when(userRepository.findById(31L)).thenReturn(Optional.of(teacher));
        when(classSectionRepository.findAllByTeacher_UserId(31L)).thenReturn(List.of(classSection));
        when(classSection.getTeacher()).thenReturn(teacher);
        when(classSection.getClassId()).thenReturn(4L);
        when(classSection.getGradeLevel()).thenReturn(6);
        when(classSection.getSectionName()).thenReturn("6-A");

        List<ClassResponse> classes = service.getTeacherClasses(31L);

        assertEquals(1, classes.size());
        assertEquals(4L, classes.get(0).classId());
        verify(classSectionRepository).findAllByTeacher_UserId(31L);
    }

    @Test
    void assignSubjectRejectsClassOwnedByAnotherTeacher() {
        UserEntity teacher = user(41L, "Teacher");
        ClassSectionEntity otherTeachersClass = classSection(99L, user(42L, "Teacher"));
        when(userRepository.findById(41L)).thenReturn(Optional.of(teacher));
        when(classSectionRepository.findById(99L)).thenReturn(Optional.of(otherTeachersClass));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.assignSubject(99L, new AssignSubjectRequest(7), 41L));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(subjectRepository, never()).findById(7);
    }

    @Test
    void assignSubjectRejectsSubjectOwnershipWithoutNarrowingLongTeacherId() {
        Long teacherId = (long) Integer.MAX_VALUE + 1;
        UserEntity teacher = user(teacherId, "Teacher");
        ClassSectionEntity ownedClass = classSection(12L, teacher);
        SubjectEntity subject = subject(7, Integer.MAX_VALUE);
        when(userRepository.findById(teacherId)).thenReturn(Optional.of(teacher));
        when(classSectionRepository.findById(12L)).thenReturn(Optional.of(ownedClass));
        when(subjectRepository.findById(7)).thenReturn(Optional.of(subject));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.assignSubject(12L, new AssignSubjectRequest(7), teacherId));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(classSubjectRepository, never()).saveAndFlush(any(ClassSubjectEntity.class));
    }

    @Test
    void assignSubjectReturnsConflictWhenAlreadyAssigned() {
        UserEntity teacher = user(51L, "Teacher");
        ClassSectionEntity ownedClass = classSection(13L, teacher);
        SubjectEntity subject = subject(8, 51);
        ClassSubjectEntity existingAssignment = mock(ClassSubjectEntity.class);
        when(existingAssignment.getSubject()).thenReturn(subject);
        when(userRepository.findById(51L)).thenReturn(Optional.of(teacher));
        when(classSectionRepository.findById(13L)).thenReturn(Optional.of(ownedClass));
        when(subjectRepository.findById(8)).thenReturn(Optional.of(subject));
        when(classSubjectRepository.findAllByClassSection_ClassId(13L))
                .thenReturn(List.of(existingAssignment));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.assignSubject(13L, new AssignSubjectRequest(8), 51L));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(classSubjectRepository, never()).saveAndFlush(any(ClassSubjectEntity.class));
    }

    @Test
    void enrollStudentRejectsClassOwnedByAnotherTeacher() {
        UserEntity teacher = user(61L, "Teacher");
        ClassSectionEntity otherTeachersClass = classSection(14L, user(62L, "Teacher"));
        when(userRepository.findById(61L)).thenReturn(Optional.of(teacher));
        when(classSectionRepository.findById(14L)).thenReturn(Optional.of(otherTeachersClass));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.enrollStudent(14L, new EnrollStudentRequest(71L), 61L));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(userRepository, never()).findById(71L);
    }

    @Test
    void enrollStudentRequiresTargetAccountToHaveStudentRole() {
        UserEntity teacher = user(63L, "Teacher");
        UserEntity target = user(73L, "Teacher");
        ClassSectionEntity ownedClass = classSection(18L, teacher);
        when(userRepository.findById(63L)).thenReturn(Optional.of(teacher));
        when(classSectionRepository.findById(18L)).thenReturn(Optional.of(ownedClass));
        when(userRepository.findById(73L)).thenReturn(Optional.of(target));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.enrollStudent(18L, new EnrollStudentRequest(73L), 63L));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(classEnrollmentRepository, never()).findByStudent_UserId(73L);
    }

    @Test
    void getMyEnrollmentRequiresStudentRole() {
        UserEntity teacher = user(81L, "Teacher");
        when(userRepository.findById(81L)).thenReturn(Optional.of(teacher));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getMyEnrollment(81L));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(classEnrollmentRepository, never()).findByStudent_UserId(81L);
    }

    @Test
    void enrollStudentRejectsStudentAlreadyEnrolledElsewhere() {
        UserEntity teacher = user(91L, "Teacher");
        UserEntity student = user(92L, "Student");
        ClassSectionEntity ownedClass = classSection(15L, teacher);
        when(userRepository.findById(91L)).thenReturn(Optional.of(teacher));
        when(userRepository.findById(92L)).thenReturn(Optional.of(student));
        when(classSectionRepository.findById(15L)).thenReturn(Optional.of(ownedClass));
        when(classEnrollmentRepository.findByStudent_UserId(92L))
                .thenReturn(Optional.of(mock(ClassEnrollmentEntity.class)));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.enrollStudent(15L, new EnrollStudentRequest(92L), 91L));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(classEnrollmentRepository, never()).saveAndFlush(any(ClassEnrollmentEntity.class));
    }

    @Test
    void enrollStudentPersistsStudentAndReturnsEnrollmentDto() {
        UserEntity teacher = user(101L, "Teacher");
        UserEntity student = user(102L, "Student");
        ClassSectionEntity ownedClass = classSection(16L, teacher);
        when(userRepository.findById(101L)).thenReturn(Optional.of(teacher));
        when(userRepository.findById(102L)).thenReturn(Optional.of(student));
        when(classSectionRepository.findById(16L)).thenReturn(Optional.of(ownedClass));
        when(classEnrollmentRepository.findByStudent_UserId(102L)).thenReturn(Optional.empty());
        when(classEnrollmentRepository.saveAndFlush(any(ClassEnrollmentEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        StudentEnrollmentResponse response = service.enrollStudent(
                16L,
                new EnrollStudentRequest(102L),
                101L);

        assertEquals(102L, response.studentId());
        assertEquals("User 102", response.studentName());
        assertEquals(16L, response.classId());
        assertEquals(6, response.gradeLevel());
        assertEquals("6-A", response.sectionName());
        verify(classEnrollmentRepository).saveAndFlush(any(ClassEnrollmentEntity.class));
    }

    @Test
    void getMyEnrollmentQueriesAndReturnsOnlyAuthenticatedStudentsEnrollment() {
        UserEntity student = user(111L, "Student");
        ClassSectionEntity classSection = classSection(17L, user(112L, "Teacher"));
        ClassEnrollmentEntity enrollment = new ClassEnrollmentEntity(classSection, student);
        when(userRepository.findById(111L)).thenReturn(Optional.of(student));
        when(classEnrollmentRepository.findByStudent_UserId(111L)).thenReturn(Optional.of(enrollment));

        StudentEnrollmentResponse response = service.getMyEnrollment(111L);

        assertEquals(111L, response.studentId());
        assertEquals(17L, response.classId());
        verify(classEnrollmentRepository).findByStudent_UserId(111L);
    }

    private UserEntity user(Long userId, String role) {
        UserEntity user = mock(UserEntity.class);
        when(user.getUserId()).thenReturn(userId);
        when(user.getFullName()).thenReturn("User " + userId);
        when(user.getRole()).thenReturn(role);
        return user;
    }

    private ClassSectionEntity classSection(Long classId, UserEntity teacher) {
        ClassSectionEntity classSection = mock(ClassSectionEntity.class);
        when(classSection.getClassId()).thenReturn(classId);
        when(classSection.getTeacher()).thenReturn(teacher);
        when(classSection.getGradeLevel()).thenReturn(6);
        when(classSection.getSectionName()).thenReturn("6-A");
        return classSection;
    }

    private SubjectEntity subject(int subjectId, int teacherId) {
        SubjectEntity subject = mock(SubjectEntity.class);
        when(subject.getSubjectId()).thenReturn(subjectId);
        when(subject.getTeacherId()).thenReturn(teacherId);
        when(subject.getName()).thenReturn("English");
        return subject;
    }
}
