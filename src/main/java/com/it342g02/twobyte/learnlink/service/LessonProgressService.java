package com.it342g02.twobyte.learnlink.service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.it342g02.twobyte.learnlink.dto.LessonProgressResponse;
import com.it342g02.twobyte.learnlink.entity.ClassEnrollmentEntity;
import com.it342g02.twobyte.learnlink.entity.ClassSubjectEntity;
import com.it342g02.twobyte.learnlink.entity.LessonProgressEntity;
import com.it342g02.twobyte.learnlink.entity.TopicEntity;
import com.it342g02.twobyte.learnlink.entity.UserEntity;
import com.it342g02.twobyte.learnlink.repository.ClassEnrollmentRepository;
import com.it342g02.twobyte.learnlink.repository.ClassSubjectRepository;
import com.it342g02.twobyte.learnlink.repository.LessonProgressRepository;
import com.it342g02.twobyte.learnlink.repository.TopicRepository;
import com.it342g02.twobyte.learnlink.repository.UserRepository;

@Service
public class LessonProgressService {

    private final LessonProgressRepository lessonProgressRepository;
    private final UserRepository userRepository;
    private final TopicRepository topicRepository;
    private final ClassEnrollmentRepository classEnrollmentRepository;
    private final ClassSubjectRepository classSubjectRepository;

    public LessonProgressService(
            LessonProgressRepository lessonProgressRepository,
            UserRepository userRepository,
            TopicRepository topicRepository,
            ClassEnrollmentRepository classEnrollmentRepository,
            ClassSubjectRepository classSubjectRepository) {
        this.lessonProgressRepository = lessonProgressRepository;
        this.userRepository = userRepository;
        this.topicRepository = topicRepository;
        this.classEnrollmentRepository = classEnrollmentRepository;
        this.classSubjectRepository = classSubjectRepository;
    }

    @Transactional
    public LessonProgressResponse markTopicCompleted(Long studentId, int topicId) {
        if (topicId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Topic ID must be positive.");
        }
        UserEntity student = requireStudent(studentId);
        TopicEntity topic = topicRepository.findById(topicId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lesson not found."));
        requireTopicAssignedToStudentClass(studentId, topic);

        Optional<LessonProgressEntity> existing =
                lessonProgressRepository.findByStudent_UserIdAndTopic_TopicId(studentId, topicId);
        if (existing.isPresent()) {
            return toResponse(existing.get());
        }

        LessonProgressEntity progress = new LessonProgressEntity(student, topic, Instant.now());
        try {
            return toResponse(lessonProgressRepository.saveAndFlush(progress));
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Lesson completion already exists.",
                    exception);
        }
    }

    @Transactional(readOnly = true)
    public List<LessonProgressEntity> getStudentProgress(Long studentId) {
        requireStudent(studentId);
        return lessonProgressRepository.findAllByStudent_UserId(studentId);
    }

    private UserEntity requireStudent(Long studentId) {
        if (studentId == null || studentId <= 0) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }
        UserEntity student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found."));
        if (!"Student".equals(student.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only students can update lesson progress.");
        }
        return student;
    }

    private void requireTopicAssignedToStudentClass(Long studentId, TopicEntity topic) {
        ClassEnrollmentEntity enrollment = classEnrollmentRepository.findByStudent_UserId(studentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "A class enrollment is required to complete lessons."));
        Long classId = enrollment.getClassSection().getClassId();
        boolean assigned = classSubjectRepository.findAllByClassSection_ClassId(classId).stream()
                .map(ClassSubjectEntity::getSubject)
                .anyMatch(subject -> subject.getSubjectId() == topic.getSubjectId());
        if (!assigned) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "This lesson is not assigned to the student's class.");
        }
    }

    private LessonProgressResponse toResponse(LessonProgressEntity progress) {
        return new LessonProgressResponse(
                progress.getTopic().getTopicId(),
                true,
                progress.getCompletedAt());
    }
}
