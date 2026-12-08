package com.it342g02.twobyte.learnlink.service;

import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.it342g02.twobyte.learnlink.dto.QuestionManagementResponse;
import com.it342g02.twobyte.learnlink.dto.QuestionRequest;
import com.it342g02.twobyte.learnlink.dto.QuizResponse;
import com.it342g02.twobyte.learnlink.dto.StudentQuestionResponse;
import com.it342g02.twobyte.learnlink.entity.QuestionEntity;
import com.it342g02.twobyte.learnlink.entity.QuizEntity;
import com.it342g02.twobyte.learnlink.repository.QuestionRepository;

@Service
public class QuestionService {

    private final QuestionRepository questionRepository;
    private final QuizService quizService;

    public QuestionService(QuestionRepository questionRepository, QuizService quizService) {
        this.questionRepository = questionRepository;
        this.quizService = quizService;
    }

    @Transactional
    public StudentQuestionResponse postQuestion(QuestionRequest request, Long teacherUserId) {
        validateRequest(request);
        quizService.requireTeacherQuiz(request.quizId(), teacherUserId);
        List<String> options = normalizedOptions(request.options());
        String correctAnswer = validateCorrectAnswer(request.correctAnswer(), options);

        QuestionEntity question = new QuestionEntity(
                request.quizId(),
                request.questionText().trim(),
                request.type().trim(),
                correctAnswer);
        question.setOptions(options);
        return toStudentResponse(questionRepository.save(question));
    }

    @Transactional(readOnly = true)
    public List<StudentQuestionResponse> getAllQuestions(Long userId) {
        List<Integer> quizIds = quizService.getAllQuizzes(userId).stream()
                .map(QuizResponse::quizId)
                .toList();
        if (quizIds.isEmpty()) {
            return List.of();
        }
        return questionRepository.findAllByQuizIdIn(quizIds).stream()
                .map(this::toStudentResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StudentQuestionResponse> getStudentQuestionsForQuiz(int quizId, Long studentUserId) {
        quizService.requireStudentQuiz(quizId, studentUserId);
        return questionRepository.findAllByQuizId(quizId).stream()
                .map(this::toStudentResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<QuestionManagementResponse> getTeacherQuestionsForQuiz(int quizId, Long teacherUserId) {
        quizService.requireTeacherQuiz(quizId, teacherUserId);
        return questionRepository.findAllByQuizId(quizId).stream()
                .map(this::toManagementResponse)
                .toList();
    }

    @Transactional
    public StudentQuestionResponse putQuestion(int id, QuestionRequest request, Long teacherUserId) {
        validateRequest(request);
        QuestionEntity question = questionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Question not found."));
        quizService.requireTeacherQuiz(question.getQuizId(), teacherUserId);
        quizService.requireTeacherQuiz(request.quizId(), teacherUserId);

        List<String> options = normalizedOptions(request.options());
        String correctAnswer = validateCorrectAnswer(request.correctAnswer(), options);
        question.setQuizId(request.quizId());
        question.setQuestionText(request.questionText().trim());
        question.setType(request.type().trim());
        question.setOptions(options);
        question.setCorrectAnswer(correctAnswer);
        return toStudentResponse(questionRepository.save(question));
    }

    @Transactional
    public String deleteQuestion(int id, Long teacherUserId) {
        QuestionEntity question = questionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Question not found."));
        quizService.requireTeacherQuiz(question.getQuizId(), teacherUserId);
        questionRepository.delete(question);
        return "Question successfully deleted!";
    }

    private void validateRequest(QuestionRequest request) {
        if (request == null
                || request.quizId() == null
                || request.quizId() <= 0
                || request.questionText() == null
                || request.questionText().isBlank()
                || request.questionText().length() > 255
                || request.type() == null
                || request.type().isBlank()
                || request.type().length() > 64
                || request.options() == null
                || request.options().size() < 2
                || request.correctAnswer() == null
                || request.correctAnswer().isBlank()
                || request.correctAnswer().length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Valid question data is required.");
        }
    }

    private List<String> normalizedOptions(List<String> suppliedOptions) {
        List<String> options = suppliedOptions.stream()
                .map(option -> option == null ? "" : option.trim())
                .toList();
        if (options.stream().anyMatch(String::isBlank)
                || options.stream().map(option -> option.toLowerCase(Locale.ROOT)).distinct().count() != options.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Answer options must be non-empty and unique.");
        }
        return options;
    }

    private String validateCorrectAnswer(String suppliedAnswer, List<String> options) {
        String correctAnswer = suppliedAnswer.trim();
        if (options.stream().noneMatch(option -> option.equalsIgnoreCase(correctAnswer))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The correct answer must match one of the answer options.");
        }
        return correctAnswer;
    }

    private StudentQuestionResponse toStudentResponse(QuestionEntity question) {
        return new StudentQuestionResponse(
                question.getQuestionId(),
                question.getQuizId(),
                question.getQuestionText(),
                question.getType(),
                List.copyOf(question.getOptions()));
    }

    private QuestionManagementResponse toManagementResponse(QuestionEntity question) {
        return new QuestionManagementResponse(
                question.getQuestionId(),
                question.getQuizId(),
                question.getQuestionText(),
                question.getType(),
                List.copyOf(question.getOptions()),
                question.getCorrectAnswer());
    }
}
