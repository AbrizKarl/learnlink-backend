package com.it342g02.twobyte.learnlink.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.it342g02.twobyte.learnlink.dto.QuizAttemptResponse;
import com.it342g02.twobyte.learnlink.dto.StudentDashboardResponse;
import com.it342g02.twobyte.learnlink.dto.StudentEnrollmentResponse;
import com.it342g02.twobyte.learnlink.dto.StudentLessonResponse;
import com.it342g02.twobyte.learnlink.entity.ClassEnrollmentEntity;
import com.it342g02.twobyte.learnlink.entity.ClassSubjectEntity;
import com.it342g02.twobyte.learnlink.entity.LessonProgressEntity;
import com.it342g02.twobyte.learnlink.entity.QuizAttemptEntity;
import com.it342g02.twobyte.learnlink.entity.QuizEntity;
import com.it342g02.twobyte.learnlink.entity.SubjectEntity;
import com.it342g02.twobyte.learnlink.entity.TopicEntity;
import com.it342g02.twobyte.learnlink.entity.UserEntity;
import com.it342g02.twobyte.learnlink.repository.ClassEnrollmentRepository;
import com.it342g02.twobyte.learnlink.repository.ClassSubjectRepository;
import com.it342g02.twobyte.learnlink.repository.LessonProgressRepository;
import com.it342g02.twobyte.learnlink.repository.QuizAttemptRepository;
import com.it342g02.twobyte.learnlink.repository.QuizRepository;
import com.it342g02.twobyte.learnlink.repository.TopicRepository;
import com.it342g02.twobyte.learnlink.repository.UserRepository;

@Service
public class StudentDashboardService {

    private final UserRepository userRepository;
    private final ClassEnrollmentRepository classEnrollmentRepository;
    private final ClassSubjectRepository classSubjectRepository;
    private final TopicRepository topicRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final QuizRepository quizRepository;
    private final QuizAttemptRepository quizAttemptRepository;

    public StudentDashboardService(
            UserRepository userRepository,
            ClassEnrollmentRepository classEnrollmentRepository,
            ClassSubjectRepository classSubjectRepository,
            TopicRepository topicRepository,
            LessonProgressRepository lessonProgressRepository,
            QuizRepository quizRepository,
            QuizAttemptRepository quizAttemptRepository) {
        this.userRepository = userRepository;
        this.classEnrollmentRepository = classEnrollmentRepository;
        this.classSubjectRepository = classSubjectRepository;
        this.topicRepository = topicRepository;
        this.lessonProgressRepository = lessonProgressRepository;
        this.quizRepository = quizRepository;
        this.quizAttemptRepository = quizAttemptRepository;
    }

    @Transactional(readOnly = true)
    public StudentDashboardResponse getDashboard(Long studentId) {
        UserEntity student = requireStudent(studentId);
        ClassEnrollmentEntity enrollment = classEnrollmentRepository.findByStudent_UserId(studentId)
                .orElse(null);
        if (enrollment == null) {
            return new StudentDashboardResponse(null, 0, 0, null, List.of(), List.of());
        }

        Long classId = enrollment.getClassSection().getClassId();
        List<ClassSubjectEntity> assignments =
                classSubjectRepository.findAllByClassSection_ClassId(classId);
        List<SubjectEntity> subjects = assignments.stream()
                .map(ClassSubjectEntity::getSubject)
                .toList();
        Set<Integer> subjectIds = new HashSet<>();
        subjects.forEach(subject -> subjectIds.add(subject.getSubjectId()));

        List<TopicEntity> topics = subjectIds.isEmpty()
                ? List.of()
                : topicRepository.findAllBySubjectIdIn(subjectIds).stream()
                        .sorted(Comparator.comparing(TopicEntity::getTitle))
                        .toList();
        Set<Integer> topicIds = new HashSet<>();
        topics.forEach(topic -> topicIds.add(topic.getTopicId()));

        Map<Integer, Instant> completedAtByTopicId = new HashMap<>();
        List<LessonProgressEntity> progressRecords = topicIds.isEmpty()
                ? List.of()
                : lessonProgressRepository.findAllByTopic_TopicIdIn(topicIds);
        progressRecords.stream()
                .filter(progress -> progress.getStudent().getUserId().equals(studentId))
                .forEach(progress -> completedAtByTopicId.put(
                        progress.getTopic().getTopicId(),
                        progress.getCompletedAt()));

        List<StudentLessonResponse> lessons = new ArrayList<>();
        for (TopicEntity topic : topics) {
            String subjectName = subjects.stream()
                    .filter(subject -> subject.getSubjectId() == topic.getSubjectId())
                    .map(SubjectEntity::getName)
                    .findFirst()
                    .orElse(null);
            lessons.add(new StudentLessonResponse(
                    topic.getTopicId(),
                    topic.getTitle(),
                    subjectName,
                    completedAtByTopicId.containsKey(topic.getTopicId()),
                    completedAtByTopicId.get(topic.getTopicId())));
        }

        List<Integer> quizIds = topicIds.isEmpty()
                ? List.of()
                : quizRepository.findAllByTopicIdIn(topicIds).stream()
                        .map(QuizEntity::getQuizId)
                        .toList();
        List<QuizAttemptResponse> attempts = List.of();
        if (!quizIds.isEmpty() && studentId <= Integer.MAX_VALUE) {
            attempts = quizAttemptRepository.findAllByStudentIdInAndQuizIdInOrderByDateTakenDesc(
                            List.of(studentId.intValue()), quizIds)
                    .stream()
                    .map(this::toResponse)
                    .toList();
        }

        int totalLessons = topics.size();
        int completedLessons = completedAtByTopicId.size();
        Integer completionPercentage = totalLessons == 0
                ? null
                : Math.round(completedLessons * 100.0f / totalLessons);
        StudentEnrollmentResponse enrollmentResponse = new StudentEnrollmentResponse(
                student.getUserId(),
                student.getFullName(),
                enrollment.getClassSection().getClassId(),
                enrollment.getClassSection().getGradeLevel(),
                enrollment.getClassSection().getSectionName());

        return new StudentDashboardResponse(
                enrollmentResponse,
                totalLessons,
                completedLessons,
                completionPercentage,
                lessons,
                attempts);
    }

    private UserEntity requireStudent(Long studentId) {
        if (studentId == null || studentId <= 0) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }
        UserEntity student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found."));
        if (!"Student".equals(student.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only students can view this dashboard.");
        }
        return student;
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
