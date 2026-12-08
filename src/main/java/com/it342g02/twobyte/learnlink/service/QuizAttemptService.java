package com.it342g02.twobyte.learnlink.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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

@Service
public class QuizAttemptService {

    private final QuizAttemptRepository quizAttemptRepository;
    private final UserRepository userRepository;
    private final ClassSectionRepository classSectionRepository;
    private final ClassEnrollmentRepository classEnrollmentRepository;

    public QuizAttemptService(
            QuizAttemptRepository quizAttemptRepository,
            UserRepository userRepository,
            ClassSectionRepository classSectionRepository,
            ClassEnrollmentRepository classEnrollmentRepository) {
        this.quizAttemptRepository = quizAttemptRepository;
        this.userRepository = userRepository;
        this.classSectionRepository = classSectionRepository;
        this.classEnrollmentRepository = classEnrollmentRepository;
    }

    @Transactional(readOnly = true)
    public List<QuizAttemptResponse> getAttemptsForUser(Long userId) {
        UserEntity user = requireAccount(userId);
        if ("Student".equals(user.getRole())) {
            return studentAttempts(userId);
        }
        if ("Teacher".equals(user.getRole())) {
            return teacherAttempts(userId);
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This account cannot view quiz attempts.");
    }

    @Transactional(readOnly = true)
    public List<QuizAttemptResponse> getStudentAttempts(Long studentId) {
        UserEntity user = requireAccount(studentId);
        if (!"Student".equals(user.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only students can view their quiz attempts.");
        }
        return studentAttempts(studentId);
    }

    private List<QuizAttemptResponse> studentAttempts(Long studentId) {
        int legacyStudentId = requireLegacyStudentId(studentId);
        return quizAttemptRepository.findAllByStudentIdOrderByDateTakenDesc(legacyStudentId).stream()
                .map(this::toResponse)
                .toList();
    }

    private List<QuizAttemptResponse> teacherAttempts(Long teacherId) {
        Set<Integer> studentIds = new LinkedHashSet<>();
        for (ClassSectionEntity classSection : classSectionRepository.findAllByTeacher_UserId(teacherId)) {
            for (ClassEnrollmentEntity enrollment
                    : classEnrollmentRepository.findAllByClassSection_ClassId(classSection.getClassId())) {
                Long studentId = enrollment.getStudent().getUserId();
                if (studentId != null
                        && studentId > 0
                        && studentId <= Integer.MAX_VALUE) {
                    studentIds.add(studentId.intValue());
                }
            }
        }
        if (studentIds.isEmpty()) {
            return List.of();
        }
        return quizAttemptRepository.findAllByStudentIdInOrderByDateTakenDesc(studentIds).stream()
                .map(this::toResponse)
                .toList();
    }

    private int requireLegacyStudentId(Long studentId) {
        if (studentId == null || studentId <= 0 || studentId > Integer.MAX_VALUE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Student ID is outside the supported range for historical quiz attempts.");
        }
        return studentId.intValue();
    }

    private UserEntity requireAccount(Long userId) {
        if (userId == null || userId <= 0) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found."));
    }

    private QuizAttemptResponse toResponse(QuizAttemptEntity attempt) {
        return new QuizAttemptResponse(
                attempt.getAttemptId(),
                attempt.getStudentId(),
                attempt.getQuizId(),
                attempt.getScore(),
                attempt.getTotalQuestions(),
                attempt.getDateTaken());
    }
}
