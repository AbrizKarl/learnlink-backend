package com.it342g02.twobyte.learnlink.service;

import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.it342g02.twobyte.learnlink.dto.TopicRequest;
import com.it342g02.twobyte.learnlink.dto.TopicResponse;
import com.it342g02.twobyte.learnlink.entity.ClassEnrollmentEntity;
import com.it342g02.twobyte.learnlink.entity.ClassSubjectEntity;
import com.it342g02.twobyte.learnlink.entity.SubjectEntity;
import com.it342g02.twobyte.learnlink.entity.TopicEntity;
import com.it342g02.twobyte.learnlink.entity.UserEntity;
import com.it342g02.twobyte.learnlink.repository.ClassEnrollmentRepository;
import com.it342g02.twobyte.learnlink.repository.ClassSubjectRepository;
import com.it342g02.twobyte.learnlink.repository.SubjectRepository;
import com.it342g02.twobyte.learnlink.repository.TopicRepository;
import com.it342g02.twobyte.learnlink.repository.UserRepository;

@Service
public class TopicService {

    private static final String TEACHER = "Teacher";
    private static final String STUDENT = "Student";

    private final TopicRepository topicRepository;
    private final SubjectRepository subjectRepository;
    private final UserRepository userRepository;
    private final ClassEnrollmentRepository classEnrollmentRepository;
    private final ClassSubjectRepository classSubjectRepository;

    public TopicService(
            TopicRepository topicRepository,
            SubjectRepository subjectRepository,
            UserRepository userRepository,
            ClassEnrollmentRepository classEnrollmentRepository,
            ClassSubjectRepository classSubjectRepository) {
        this.topicRepository = topicRepository;
        this.subjectRepository = subjectRepository;
        this.userRepository = userRepository;
        this.classEnrollmentRepository = classEnrollmentRepository;
        this.classSubjectRepository = classSubjectRepository;
    }

    @Transactional
    public TopicResponse postTopic(TopicRequest request, Long teacherUserId) {
        requireUserWithRole(teacherUserId, TEACHER);
        validateRequest(request);
        requireOwnedSubject(request.subjectId(), teacherUserId);
        TopicEntity topic = new TopicEntity(
                request.subjectId(),
                request.title().trim(),
                request.lessonContent().trim());
        return toResponse(topicRepository.save(topic));
    }

    @Transactional(readOnly = true)
    public List<TopicResponse> getAllTopics(Long userId) {
        UserEntity user = requireAccount(userId);
        List<Integer> visibleSubjectIds;
        if (TEACHER.equals(user.getRole())) {
            Integer teacherId = legacyTeacherIdIfRepresentable(userId);
            if (teacherId == null) {
                return List.of();
            }
            visibleSubjectIds = subjectRepository.findAllByTeacherId(teacherId).stream()
                    .map(SubjectEntity::getSubjectId)
                    .toList();
        } else if (STUDENT.equals(user.getRole())) {
            Optional<ClassEnrollmentEntity> enrollment = classEnrollmentRepository.findByStudent_UserId(userId);
            if (enrollment.isEmpty()) {
                return List.of();
            }
            Long classId = enrollment.get().getClassSection().getClassId();
            visibleSubjectIds = classSubjectRepository.findAllByClassSection_ClassId(classId).stream()
                    .map(ClassSubjectEntity::getSubject)
                    .map(SubjectEntity::getSubjectId)
                    .toList();
        } else {
            throw unsupportedRole();
        }

        if (visibleSubjectIds.isEmpty()) {
            return List.of();
        }
        return topicRepository.findAllBySubjectIdIn(visibleSubjectIds).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TopicResponse getTopicForTeacher(int topicId, Long teacherUserId) {
        requireUserWithRole(teacherUserId, TEACHER);
        return toResponse(requireOwnedTopic(topicId, teacherUserId));
    }

    @Transactional(readOnly = true)
    public TopicResponse getTopicForStudent(int topicId, Long studentUserId) {
        requireUserWithRole(studentUserId, STUDENT);
        TopicEntity topic = topicRepository.findById(topicId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Topic " + topicId + " does not exist."));
        requireTopicAssignedToStudent(studentUserId, topic);
        return toResponse(topic);
    }

    @Transactional
    public TopicResponse putTopic(int id, TopicRequest request, Long teacherUserId) {
        requireUserWithRole(teacherUserId, TEACHER);
        validateRequest(request);
        TopicEntity topic = requireOwnedTopic(id, teacherUserId);
        requireOwnedSubject(request.subjectId(), teacherUserId);
        topic.setSubjectId(request.subjectId());
        topic.setTitle(request.title().trim());
        topic.setLessonContent(request.lessonContent().trim());
        return toResponse(topicRepository.save(topic));
    }

    @Transactional
    public String deleteTopic(int id, Long teacherUserId) {
        requireUserWithRole(teacherUserId, TEACHER);
        TopicEntity topic = requireOwnedTopic(id, teacherUserId);
        topicRepository.delete(topic);
        return "Topic " + id + " is successfully deleted!";
    }

    private TopicEntity requireOwnedTopic(int topicId, Long teacherUserId) {
        TopicEntity topic = topicRepository.findById(topicId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Topic " + topicId + " does not exist."));
        requireOwnedSubject(topic.getSubjectId(), teacherUserId);
        return topic;
    }

    private SubjectEntity requireOwnedSubject(int subjectId, Long teacherUserId) {
        SubjectEntity subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Subject not found."));
        if ((long) subject.getTeacherId() != teacherUserId) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not manage this subject.");
        }
        return subject;
    }

    private void requireTopicAssignedToStudent(Long studentUserId, TopicEntity topic) {
        ClassEnrollmentEntity enrollment = classEnrollmentRepository.findByStudent_UserId(studentUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "A class enrollment is required to access this lesson."));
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

    private Integer legacyTeacherIdIfRepresentable(Long userId) {
        if (userId < Integer.MIN_VALUE || userId > Integer.MAX_VALUE) {
            return null;
        }
        return userId.intValue();
    }

    private void validateRequest(TopicRequest request) {
        if (request == null
                || request.subjectId() == null
                || request.subjectId() <= 0
                || request.title() == null
                || request.title().isBlank()
                || request.title().length() > 255
                || request.lessonContent() == null
                || request.lessonContent().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid subject, title, and lesson content are required.");
        }
    }

    private ResponseStatusException unsupportedRole() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "This account cannot access lesson content.");
    }

    private TopicResponse toResponse(TopicEntity topic) {
        return new TopicResponse(
                topic.getTopicId(),
                topic.getSubjectId(),
                topic.getTitle(),
                topic.getLessonContent());
    }
}
