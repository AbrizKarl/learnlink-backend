package com.it342g02.twobyte.learnlink.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.time.LocalDate;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.it342g02.twobyte.learnlink.dto.QuizGradeResponse;
import com.it342g02.twobyte.learnlink.dto.QuizAttemptResponse;
import com.it342g02.twobyte.learnlink.dto.QuizSubmissionRequest;
import com.it342g02.twobyte.learnlink.entity.QuestionEntity;
import com.it342g02.twobyte.learnlink.entity.QuizAttemptEntity;
import com.it342g02.twobyte.learnlink.entity.QuizEntity;
import com.it342g02.twobyte.learnlink.repository.QuestionRepository;
import com.it342g02.twobyte.learnlink.repository.QuizAttemptRepository;
import com.it342g02.twobyte.learnlink.repository.QuizRepository;

@Service
public class QuizGradingService {

    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final QuizService quizService;

    public QuizGradingService(
            QuizRepository quizRepository,
            QuestionRepository questionRepository,
            QuizAttemptRepository quizAttemptRepository,
            QuizService quizService) {
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.quizService = quizService;
    }

    public QuizGradeResponse gradeQuiz(int quizId, int studentId, QuizSubmissionRequest request) {
        quizService.requireStudentQuiz(quizId, (long) studentId);
        QuizEntity quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Quiz not found"));
        List<QuestionEntity> questions = questionRepository.findAllByQuizId(quizId);
        if (questions.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This quiz has no questions to grade.");
        }
        if (request == null || request.getAnswers() == null || request.getAnswers().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Submit an answer for every question.");
        }

        Map<Integer, String> submittedAnswers = new HashMap<>();
        for (QuizSubmissionRequest.SubmittedAnswer submitted : request.getAnswers()) {
            if (submitted == null || submitted.questionId() == null
                    || submitted.answer() == null || submitted.answer().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Each submitted answer needs a question ID and answer.");
            }
            if (submittedAnswers.putIfAbsent(submitted.questionId(), submitted.answer().trim()) != null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A question may only be answered once.");
            }
        }

        Set<Integer> quizQuestionIds = new HashSet<>();
        for (QuestionEntity question : questions) {
            quizQuestionIds.add(question.getQuestionId());
        }
        if (!submittedAnswers.keySet().equals(quizQuestionIds)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Submit exactly one answer for every question in this quiz.");
        }

        int score = 0;
        List<QuizGradeResponse.AnswerFeedback> feedback = new ArrayList<>();
        for (QuestionEntity question : questions) {
            List<String> options = question.getOptions();
            String correctAnswer = question.getCorrectAnswer();
            if (options == null || options.size() < 2 || correctAnswer == null
                    || options.stream().noneMatch(option -> option.equalsIgnoreCase(correctAnswer))) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "A quiz question is missing valid answer options or a correct answer.");
            }

            String answer = submittedAnswers.get(question.getQuestionId());
            if (options.stream().noneMatch(option -> option.equalsIgnoreCase(answer))) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "A submitted answer is not one of the question's options.");
            }
            boolean correct = correctAnswer.equalsIgnoreCase(answer);
            if (correct) {
                score++;
            }
            feedback.add(new QuizGradeResponse.AnswerFeedback(
                    question.getQuestionId(),
                    correct,
                    correct ? "Correct." : "Incorrect."));
        }

        int totalQuestions = questions.size();
        int percentage = Math.round(score * 100.0f / totalQuestions);
        QuizGradeResponse result = new QuizGradeResponse(
                quizId,
                score,
                totalQuestions,
                percentage,
                percentage >= quiz.getPassingScore(),
                feedback);
        quizAttemptRepository.save(
                new QuizAttemptEntity(studentId, quizId, score, LocalDate.now(), totalQuestions));
        return result;
    }

    public List<QuizAttemptResponse> getStudentAttempts(int studentId) {
        return quizAttemptRepository.findAllByStudentIdOrderByDateTakenDesc(studentId).stream()
                .map(attempt -> new QuizAttemptResponse(
                        attempt.getAttemptId(),
                        attempt.getStudentId(),
                        attempt.getQuizId(),
                        attempt.getScore(),
                        attempt.getTotalQuestions(),
                        attempt.getDateTaken()))
                .toList();
    }
}
