package com.it342g02.twobyte.learnlink.service;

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

import com.it342g02.twobyte.learnlink.dto.AvailableStudentResponse;
import com.it342g02.twobyte.learnlink.dto.ClassStudentResponse;
import com.it342g02.twobyte.learnlink.dto.ClassSubjectResponse;
import com.it342g02.twobyte.learnlink.dto.QuizPerformanceResponse;
import com.it342g02.twobyte.learnlink.dto.TeacherClassPerformanceResponse;
import com.it342g02.twobyte.learnlink.entity.ClassEnrollmentEntity;
import com.it342g02.twobyte.learnlink.entity.ClassSectionEntity;
import com.it342g02.twobyte.learnlink.entity.ClassSubjectEntity;
import com.it342g02.twobyte.learnlink.entity.LessonProgressEntity;
import com.it342g02.twobyte.learnlink.entity.QuizAttemptEntity;
import com.it342g02.twobyte.learnlink.entity.QuizEntity;
import com.it342g02.twobyte.learnlink.entity.SubjectEntity;
import com.it342g02.twobyte.learnlink.entity.TopicEntity;
import com.it342g02.twobyte.learnlink.entity.UserEntity;
import com.it342g02.twobyte.learnlink.repository.ClassEnrollmentRepository;
import com.it342g02.twobyte.learnlink.repository.ClassSectionRepository;
import com.it342g02.twobyte.learnlink.repository.ClassSubjectRepository;
import com.it342g02.twobyte.learnlink.repository.LessonProgressRepository;
import com.it342g02.twobyte.learnlink.repository.QuizAttemptRepository;
import com.it342g02.twobyte.learnlink.repository.QuizRepository;
import com.it342g02.twobyte.learnlink.repository.TopicRepository;
import com.it342g02.twobyte.learnlink.repository.UserRepository;

@Service
public class TeacherDashboardService {

    private final UserRepository userRepository;
    private final ClassSectionRepository classSectionRepository;
    private final ClassEnrollmentRepository classEnrollmentRepository;
    private final ClassSubjectRepository classSubjectRepository;
    private final TopicRepository topicRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final QuizRepository quizRepository;
    private final QuizAttemptRepository quizAttemptRepository;

    public TeacherDashboardService(
            UserRepository userRepository,
            ClassSectionRepository classSectionRepository,
            ClassEnrollmentRepository classEnrollmentRepository,
            ClassSubjectRepository classSubjectRepository,
            TopicRepository topicRepository,
            LessonProgressRepository lessonProgressRepository,
            QuizRepository quizRepository,
            QuizAttemptRepository quizAttemptRepository) {
        this.userRepository = userRepository;
        this.classSectionRepository = classSectionRepository;
        this.classEnrollmentRepository = classEnrollmentRepository;
        this.classSubjectRepository = classSubjectRepository;
        this.topicRepository = topicRepository;
        this.lessonProgressRepository = lessonProgressRepository;
        this.quizRepository = quizRepository;
        this.quizAttemptRepository = quizAttemptRepository;
    }

    @Transactional(readOnly = true)
    public List<ClassStudentResponse> getClassStudents(Long classId, Long teacherId) {
        requireTeacher(teacherId);
        ClassSectionEntity classSection = requireOwnedClass(classId, teacherId);
        return classEnrollmentRepository.findAllByClassSection_ClassId(classSection.getClassId()).stream()
                .map(ClassEnrollmentEntity::getStudent)
                .map(student -> new ClassStudentResponse(student.getUserId(), student.getFullName()))
                .sorted(Comparator.comparing(ClassStudentResponse::studentName))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ClassSubjectResponse> getClassSubjects(Long classId, Long teacherId) {
        requireTeacher(teacherId);
        ClassSectionEntity classSection = requireOwnedClass(classId, teacherId);
        return classSubjectRepository.findAllByClassSection_ClassId(classSection.getClassId()).stream()
                .map(ClassSubjectEntity::getSubject)
                .map(subject -> new ClassSubjectResponse(subject.getSubjectId(), subject.getName()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AvailableStudentResponse> getAvailableStudents(Long teacherId) {
        requireTeacher(teacherId);
        return userRepository.findUnenrolledStudentsByRole("Student").stream()
                .map(student -> new AvailableStudentResponse(
                        student.getUserId(),
                        student.getFullName(),
                        student.getEmail()))
                .toList();
    }

    @Transactional(readOnly = true)
    public TeacherClassPerformanceResponse getClassPerformance(Long classId, Long teacherId) {
        requireTeacher(teacherId);
        ClassSectionEntity classSection = requireOwnedClass(classId, teacherId);

        List<ClassEnrollmentEntity> enrollments =
                classEnrollmentRepository.findAllByClassSection_ClassId(classId);
        Set<Long> studentIds = new HashSet<>();
        Set<Integer> legacyStudentIds = new HashSet<>();
        for (ClassEnrollmentEntity enrollment : enrollments) {
            Long studentId = enrollment.getStudent().getUserId();
            studentIds.add(studentId);
            if (studentId != null && studentId > 0 && studentId <= Integer.MAX_VALUE) {
                legacyStudentIds.add(studentId.intValue());
            }
        }

        List<ClassSubjectEntity> assignments = classSubjectRepository.findAllByClassSection_ClassId(classId);
        Set<Integer> subjectIds = new HashSet<>();
        for (ClassSubjectEntity assignment : assignments) {
            subjectIds.add(assignment.getSubject().getSubjectId());
        }
        List<TopicEntity> topics = subjectIds.isEmpty()
                ? List.of()
                : topicRepository.findAllBySubjectIdIn(subjectIds);
        Set<Integer> topicIds = new HashSet<>();
        topics.forEach(topic -> topicIds.add(topic.getTopicId()));

        int completedLessons = 0;
        if (!topicIds.isEmpty() && !studentIds.isEmpty()) {
            completedLessons = (int) lessonProgressRepository.findAllByTopic_TopicIdIn(topicIds).stream()
                    .filter(progress -> studentIds.contains(progress.getStudent().getUserId()))
                    .count();
        }
        long lessonOpportunities = (long) enrollments.size() * topics.size();
        Integer lessonCompletionPercentage = lessonOpportunities == 0
                ? null
                : Math.round(completedLessons * 100.0f / lessonOpportunities);

        List<QuizEntity> quizzes = topicIds.isEmpty()
                ? List.of()
                : quizRepository.findAllByTopicIdIn(topicIds);
        Set<Integer> quizIds = new HashSet<>();
        quizzes.forEach(quiz -> quizIds.add(quiz.getQuizId()));

        Map<Integer, ScoreAggregate> aggregates = new HashMap<>();
        for (QuizEntity quiz : quizzes) {
            aggregates.put(quiz.getQuizId(), new ScoreAggregate());
        }
        if (!legacyStudentIds.isEmpty() && !quizIds.isEmpty()) {
            List<QuizAttemptEntity> attempts = quizAttemptRepository
                    .findAllByStudentIdInAndQuizIdInOrderByDateTakenDesc(legacyStudentIds, quizIds);
            for (QuizAttemptEntity attempt : attempts) {
                Integer totalQuestions = attempt.getTotalQuestions();
                if (totalQuestions == null
                        || totalQuestions <= 0
                        || attempt.getScore() < 0
                        || attempt.getScore() > totalQuestions) {
                    continue;
                }
                aggregates.get(attempt.getQuizId())
                        .add(attempt.getScore() * 100.0 / totalQuestions);
            }
        }

        List<QuizPerformanceResponse> quizPerformance = new ArrayList<>();
        for (QuizEntity quiz : quizzes) {
            ScoreAggregate aggregate = aggregates.get(quiz.getQuizId());
            quizPerformance.add(new QuizPerformanceResponse(
                    quiz.getQuizId(),
                    quiz.getTitle(),
                    aggregate.averagePercentage(),
                    aggregate.count));
        }
        quizPerformance.sort(Comparator.comparing(QuizPerformanceResponse::quizTitle));

        ScoreAggregate overall = new ScoreAggregate();
        aggregates.values().forEach(overall::merge);
        return new TeacherClassPerformanceResponse(
                classSection.getClassId(),
                classSection.getGradeLevel(),
                classSection.getSectionName(),
                enrollments.size(),
                topics.size(),
                completedLessons,
                lessonCompletionPercentage,
                overall.count,
                overall.averagePercentage(),
                quizPerformance);
    }

    private UserEntity requireTeacher(Long teacherId) {
        if (teacherId == null || teacherId <= 0) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }
        UserEntity teacher = userRepository.findById(teacherId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account not found."));
        if (!"Teacher".equals(teacher.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only teachers can view class information.");
        }
        return teacher;
    }

    private ClassSectionEntity requireOwnedClass(Long classId, Long teacherId) {
        if (classId == null || classId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Class ID must be positive.");
        }
        ClassSectionEntity classSection = classSectionRepository.findById(classId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Class not found."));
        if (classSection.getTeacher() == null
                || !teacherId.equals(classSection.getTeacher().getUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not manage this class.");
        }
        return classSection;
    }

    private static final class ScoreAggregate {

        private double percentageTotal;
        private long count;

        private void add(double percentage) {
            percentageTotal += percentage;
            count++;
        }

        private void merge(ScoreAggregate other) {
            percentageTotal += other.percentageTotal;
            count += other.count;
        }

        private Integer averagePercentage() {
            return count == 0 ? null : (int) Math.round(percentageTotal / count);
        }
    }
}
