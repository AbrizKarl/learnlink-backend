package com.it342g02.twobyte.learnlink.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.it342g02.twobyte.learnlink.dto.QuizRequest;
import com.it342g02.twobyte.learnlink.dto.QuizResponse;
import com.it342g02.twobyte.learnlink.dto.TopicResponse;
import com.it342g02.twobyte.learnlink.entity.QuizEntity;
import com.it342g02.twobyte.learnlink.repository.QuizRepository;

@Service
public class QuizService {

    private final QuizRepository quizRepository;
    private final TopicService topicService;

    public QuizService(QuizRepository quizRepository, TopicService topicService) {
        this.quizRepository = quizRepository;
        this.topicService = topicService;
    }

    @Transactional
    public QuizResponse postQuiz(QuizRequest request, Long teacherUserId) {
        validateRequest(request);
        topicService.getTopicForTeacher(request.topicId(), teacherUserId);
        QuizEntity quiz = new QuizEntity(
                request.topicId(),
                request.title().trim(),
                request.passingScore());
        return toResponse(quizRepository.save(quiz));
    }

    @Transactional(readOnly = true)
    public List<QuizResponse> getAllQuizzes(Long userId) {
        List<Integer> topicIds = topicService.getAllTopics(userId).stream()
                .map(TopicResponse::topicId)
                .toList();
        if (topicIds.isEmpty()) {
            return List.of();
        }
        return quizRepository.findAllByTopicIdIn(topicIds).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public QuizResponse putQuiz(int id, QuizRequest request, Long teacherUserId) {
        validateRequest(request);
        QuizEntity quiz = quizRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Quiz " + id + " does not exist."));
        topicService.getTopicForTeacher(quiz.getTopicId(), teacherUserId);
        topicService.getTopicForTeacher(request.topicId(), teacherUserId);

        quiz.setTopicId(request.topicId());
        quiz.setTitle(request.title().trim());
        quiz.setPassingScore(request.passingScore());
        return toResponse(quizRepository.save(quiz));
    }

    @Transactional
    public String deleteQuiz(int id, Long teacherUserId) {
        QuizEntity quiz = requireTeacherQuiz(id, teacherUserId);
        quizRepository.delete(quiz);
        return "Quiz " + id + " is successfully deleted!";
    }

    @Transactional(readOnly = true)
    public QuizEntity requireTeacherQuiz(int quizId, Long teacherUserId) {
        QuizEntity quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Quiz not found."));
        topicService.getTopicForTeacher(quiz.getTopicId(), teacherUserId);
        return quiz;
    }

    @Transactional(readOnly = true)
    public QuizEntity requireStudentQuiz(int quizId, Long studentUserId) {
        QuizEntity quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Quiz not found."));
        topicService.getTopicForStudent(quiz.getTopicId(), studentUserId);
        return quiz;
    }

    private void validateRequest(QuizRequest request) {
        if (request == null
                || request.topicId() == null
                || request.topicId() <= 0
                || request.title() == null
                || request.title().isBlank()
                || request.title().length() > 255
                || request.passingScore() == null
                || request.passingScore() < 0
                || request.passingScore() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Valid topic, title, and passing score (0-100) are required.");
        }
    }

    private QuizResponse toResponse(QuizEntity quiz) {
        return new QuizResponse(
                quiz.getQuizId(),
                quiz.getTopicId(),
                quiz.getTitle(),
                quiz.getPassingScore());
    }
}
