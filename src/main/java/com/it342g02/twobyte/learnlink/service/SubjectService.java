
package com.it342g02.twobyte.learnlink.service;

import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.it342g02.twobyte.learnlink.dto.SubjectRequest;
import com.it342g02.twobyte.learnlink.dto.SubjectResponse;
import com.it342g02.twobyte.learnlink.entity.ClassEnrollmentEntity;
import com.it342g02.twobyte.learnlink.entity.ClassSubjectEntity;
import com.it342g02.twobyte.learnlink.entity.SubjectEntity;
import com.it342g02.twobyte.learnlink.entity.UserEntity;
import com.it342g02.twobyte.learnlink.repository.ClassEnrollmentRepository;
import com.it342g02.twobyte.learnlink.repository.ClassSubjectRepository;
import com.it342g02.twobyte.learnlink.repository.SubjectRepository;
import com.it342g02.twobyte.learnlink.repository.UserRepository;

@Service
public class SubjectService {

    private static final String TEACHER = "Teacher";
    private static final String STUDENT = "Student";

    private final SubjectRepository subjectRepository;
    private final UserRepository userRepository;
    private final ClassEnrollmentRepository classEnrollmentRepository;
    private final ClassSubjectRepository classSubjectRepository;

    public SubjectService(
            SubjectRepository subjectRepository,
            UserRepository userRepository,
            ClassEnrollmentRepository classEnrollmentRepository,
            ClassSubjectRepository classSubjectRepository) {
        this.subjectRepository = subjectRepository;
        this.userRepository = userRepository;
        this.classEnrollmentRepository = classEnrollmentRepository;
        this.classSubjectRepository = classSubjectRepository;
    }

    @Transactional
    public SubjectResponse postSubject(SubjectRequest request, Long teacherUserId) {
        UserEntity teacher = requireUserWithRole(teacherUserId, TEACHER);
        validateRequest(request);
        int legacyTeacherId = toLegacyTeacherId(teacherUserId);
        SubjectEntity subject = new SubjectEntity(
                legacyTeacherId,
                request.name().trim(),
                request.gradeLevel());
        return toResponse(subjectRepository.save(subject));
    }

    @Transactional(readOnly = true)
    public List<SubjectResponse> getAllSubjects(Long userId) {
        UserEntity user = requireAccount(userId);
        if (TEACHER.equals(user.getRole())) {
            Integer legacyTeacherId = legacyTeacherIdIfRepresentable(userId);
            if (legacyTeacherId == null) {
                return List.of();
            }
            return subjectRepository.findAllByTeacherId(legacyTeacherId).stream()
                    .map(this::toResponse)
                    .toList();
        }
        if (STUDENT.equals(user.getRole())) {
            Optional<ClassEnrollmentEntity> enrollment = classEnrollmentRepository.findByStudent_UserId(userId);
            if (enrollment.isEmpty()) {
                return List.of();
            }
            Long classId = enrollment.get().getClassSection().getClassId();
            return classSubjectRepository.findAllByClassSection_ClassId(classId).stream()
                    .map(ClassSubjectEntity::getSubject)
                    .map(this::toResponse)
                    .toList();
        }
        throw unsupportedRole();
    }

    @Transactional
    public SubjectResponse putSubject(int id, SubjectRequest request, Long teacherUserId) {
        requireUserWithRole(teacherUserId, TEACHER);
        validateRequest(request);
        SubjectEntity subject = requireOwnedSubject(id, teacherUserId);
        subject.setName(request.name().trim());
        subject.setGradeLevel(request.gradeLevel());
        return toResponse(subjectRepository.save(subject));
    }

    @Transactional
    public String deleteSubject(int id, Long teacherUserId) {
        requireUserWithRole(teacherUserId, TEACHER);
        SubjectEntity subject = requireOwnedSubject(id, teacherUserId);
        if (classSubjectRepository.existsBySubject_SubjectId(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Remove this subject from its classes before deleting it.");
        }
        subjectRepository.delete(subject);
        return "Subject successfully deleted!";
    }

    private UserEntity requireOwnedSubjectOwner(Long teacherUserId) {
        return requireUserWithRole(teacherUserId, TEACHER);
    }

    private SubjectEntity requireOwnedSubject(int subjectId, Long teacherUserId) {
        UserEntity teacher = requireOwnedSubjectOwner(teacherUserId);
        SubjectEntity subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Subject not found."));
        if ((long) subject.getTeacherId() != teacher.getUserId()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not manage this subject.");
        }
        return subject;
    }

    private UserEntity requireUserWithRole(Long userId, String expectedRole) {
        UserEntity user = requireAccount(userId);
        if (!expectedRole.equals(user.getRole())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "This operation requires the " + expectedRole + " role.");
        }
        return user;
    }

    private UserEntity requireAccount(Long userId) {
        if (userId == null || userId <= 0) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found."));
    }

    private int toLegacyTeacherId(Long userId) {
        Integer legacyId = legacyTeacherIdIfRepresentable(userId);
        if (legacyId == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "This account ID cannot be represented by the existing subject ownership field.");
        }
        return legacyId;
    }

    private Integer legacyTeacherIdIfRepresentable(Long userId) {
        if (userId < Integer.MIN_VALUE || userId > Integer.MAX_VALUE) {
            return null;
        }
        return userId.intValue();
    }

    private void validateRequest(SubjectRequest request) {
        if (request == null
                || request.name() == null
                || request.name().isBlank()
                || request.name().length() > 255
                || request.gradeLevel() == null
                || request.gradeLevel() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Valid subject name and grade level are required.");
        }
    }

    private ResponseStatusException unsupportedRole() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "This account cannot access learning subjects.");
    }

    private SubjectResponse toResponse(SubjectEntity subject) {
        return new SubjectResponse(
                subject.getSubjectId(),
                subject.getTeacherId(),
                subject.getName(),
                subject.getGradeLevel());
    }
}
