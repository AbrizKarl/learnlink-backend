package com.it342g02.twobyte.learnlink.service;

import java.util.List;
import java.util.Objects;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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

@Service
public class ClassManagementService {

    private static final String TEACHER_ROLE = "Teacher";
    private static final String STUDENT_ROLE = "Student";

    private final ClassSectionRepository classSectionRepository;
    private final ClassSubjectRepository classSubjectRepository;
    private final ClassEnrollmentRepository classEnrollmentRepository;
    private final UserRepository userRepository;
    private final SubjectRepository subjectRepository;

    public ClassManagementService(
            ClassSectionRepository classSectionRepository,
            ClassSubjectRepository classSubjectRepository,
            ClassEnrollmentRepository classEnrollmentRepository,
            UserRepository userRepository,
            SubjectRepository subjectRepository) {
        this.classSectionRepository = classSectionRepository;
        this.classSubjectRepository = classSubjectRepository;
        this.classEnrollmentRepository = classEnrollmentRepository;
        this.userRepository = userRepository;
        this.subjectRepository = subjectRepository;
    }

    @Transactional
    public ClassResponse createClass(CreateClassRequest request, Long teacherId) {
        UserEntity teacher = requireUserWithRole(teacherId, TEACHER_ROLE);
        validateCreateClassRequest(request);

        String sectionName = request.sectionName().trim();

        if (request.gradeLevel() == 6
                && classSectionRepository.existsByGradeLevelAndSectionNameIgnoreCase(6, sectionName)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Grade 6 section " + sectionName + " already exists. Please choose another section name.");
        }

        ClassSectionEntity classSection = new ClassSectionEntity(
                teacher,
                request.gradeLevel(),
                sectionName);
        return toClassResponse(classSectionRepository.save(classSection));
    }

    @Transactional(readOnly = true)
    public List<ClassResponse> getTeacherClasses(Long teacherId) {
        requireUserWithRole(teacherId, TEACHER_ROLE);
        return classSectionRepository.findAllByTeacher_UserId(teacherId).stream()
                .map(this::toClassResponse)
                .toList();
    }

    @Transactional
    public ClassSubjectResponse assignSubject(
            Long classId,
            AssignSubjectRequest request,
            Long teacherId) {
        UserEntity teacher = requireUserWithRole(teacherId, TEACHER_ROLE);
        requirePositiveId(classId, "Class ID");
        if (request == null || request.subjectId() == null || request.subjectId() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A positive subject ID is required.");
        }

        ClassSectionEntity classSection = requireOwnedClass(classId, teacher);
        SubjectEntity subject = subjectRepository.findById(request.subjectId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Subject not found."));

        long subjectTeacherId = subject.getTeacherId();
        if (subjectTeacherId != teacherId) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only the subject's teacher can assign it to a class.");
        }

        boolean alreadyAssigned = classSubjectRepository.findAllByClassSection_ClassId(classId).stream()
                .anyMatch(assignment -> assignment.getSubject().getSubjectId() == subject.getSubjectId());
        if (alreadyAssigned) {
            throw duplicateSubjectAssignment();
        }

        try {
            classSubjectRepository.saveAndFlush(new ClassSubjectEntity(classSection, subject));
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Subject is already assigned to this class.",
                    exception);
        }
        return new ClassSubjectResponse(subject.getSubjectId(), subject.getName());
    }

    @Transactional
    public StudentEnrollmentResponse enrollStudent(
            Long classId,
            EnrollStudentRequest request,
            Long teacherId) {
        UserEntity teacher = requireUserWithRole(teacherId, TEACHER_ROLE);
        requirePositiveId(classId, "Class ID");
        if (request == null || request.studentId() == null || request.studentId() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A positive student ID is required.");
        }

        ClassSectionEntity classSection = requireOwnedClass(classId, teacher);
        UserEntity student = requireUserWithRole(request.studentId(), STUDENT_ROLE);
        if (classEnrollmentRepository.findByStudent_UserId(student.getUserId()).isPresent()) {
            throw duplicateStudentEnrollment();
        }

        try {
            ClassEnrollmentEntity enrollment = classEnrollmentRepository.saveAndFlush(
                    new ClassEnrollmentEntity(classSection, student));
            return toStudentEnrollmentResponse(enrollment);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Student is already enrolled in a class.",
                    exception);
        }
    }

    @Transactional(readOnly = true)
    public StudentEnrollmentResponse getMyEnrollment(Long studentId) {
        UserEntity student = requireUserWithRole(studentId, STUDENT_ROLE);
        ClassEnrollmentEntity enrollment = classEnrollmentRepository.findByStudent_UserId(student.getUserId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No class enrollment found for this student."));
        return toStudentEnrollmentResponse(enrollment);
    }

    private UserEntity requireUserWithRole(Long userId, String expectedRole) {
        requirePositiveId(userId, "User ID");
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
        if (!expectedRole.equals(user.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "This operation requires the " + expectedRole + " role.");
        }
        return user;
    }

    private ClassSectionEntity requireOwnedClass(Long classId, UserEntity teacher) {
        ClassSectionEntity classSection = classSectionRepository.findById(classId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Class not found."));
        if (classSection.getTeacher() == null
                || !Objects.equals(classSection.getTeacher().getUserId(), teacher.getUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not manage this class.");
        }
        return classSection;
    }

    private void validateCreateClassRequest(CreateClassRequest request) {
        if (request == null
                || request.gradeLevel() == null
                || request.gradeLevel() <= 0
                || request.sectionName() == null
                || request.sectionName().isBlank()
                || request.sectionName().length() > 64) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Valid grade level and section name are required.");
        }
    }

    private void requirePositiveId(Long id, String label) {
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, label + " must be positive.");
        }
    }

    private ResponseStatusException duplicateSubjectAssignment() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Subject is already assigned to this class.");
    }

    private ResponseStatusException duplicateStudentEnrollment() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Student is already enrolled in a class.");
    }

    private ClassResponse toClassResponse(ClassSectionEntity classSection) {
        UserEntity teacher = classSection.getTeacher();
        return new ClassResponse(
                classSection.getClassId(),
                classSection.getGradeLevel(),
                classSection.getSectionName(),
                teacher.getUserId(),
                teacher.getFullName());
    }

    private StudentEnrollmentResponse toStudentEnrollmentResponse(ClassEnrollmentEntity enrollment) {
        ClassSectionEntity classSection = enrollment.getClassSection();
        UserEntity student = enrollment.getStudent();
        return new StudentEnrollmentResponse(
                student.getUserId(),
                student.getFullName(),
                classSection.getClassId(),
                classSection.getGradeLevel(),
                classSection.getSectionName());
    }
}
