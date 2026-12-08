package com.it342g02.twobyte.learnlink.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.mockito.ArgumentCaptor;
import com.it342g02.twobyte.learnlink.dto.QuizGradeResponse;
import com.it342g02.twobyte.learnlink.dto.QuizSubmissionRequest;
import com.it342g02.twobyte.learnlink.entity.QuestionEntity;
import com.it342g02.twobyte.learnlink.entity.QuizAttemptEntity;
import com.it342g02.twobyte.learnlink.entity.QuizEntity;
import com.it342g02.twobyte.learnlink.repository.QuestionRepository;
import com.it342g02.twobyte.learnlink.repository.QuizAttemptRepository;
import com.it342g02.twobyte.learnlink.repository.QuizRepository;
import org.junit.jupiter.api.Test;

class QuizGradingServiceTest {

    private final QuizRepository quizRepository = mock(QuizRepository.class);
    private final QuestionRepository questionRepository = mock(QuestionRepository.class);
    private final QuizAttemptRepository quizAttemptRepository = mock(QuizAttemptRepository.class);
    private final QuizService quizService = mock(QuizService.class);
    private final QuizGradingService gradingService =
            new QuizGradingService(quizRepository, questionRepository, quizAttemptRepository, quizService);

    @Test
    void gradesSubmittedAnswersAndReturnsFeedbackWithoutAnswerKey() throws Exception {
        QuizEntity quiz = mock(QuizEntity.class);
        when(quiz.getPassingScore()).thenReturn(60);
        when(quizRepository.findById(5)).thenReturn(Optional.of(quiz));
        QuestionEntity firstQuestion = question(11, "A");
        QuestionEntity secondQuestion = question(12, "B");
        when(questionRepository.findAllByQuizId(5)).thenReturn(List.of(firstQuestion, secondQuestion));

        QuizSubmissionRequest request = new QuizSubmissionRequest();
        request.setAnswers(List.of(
                new QuizSubmissionRequest.SubmittedAnswer(11, "A"),
                new QuizSubmissionRequest.SubmittedAnswer(12, "A")));

        LocalDate today = LocalDate.now();
        QuizGradeResponse result = gradingService.gradeQuiz(5, 23, request);

        assertEquals(1, result.score());
        assertEquals(2, result.totalQuestions());
        assertEquals(50, result.percentage());
        assertFalse(result.passed());
        assertEquals("Incorrect.", result.feedback().get(1).message());
        JsonNode responseJson = new ObjectMapper().readTree(
                new ObjectMapper().writeValueAsString(result));
        assertFalse(responseJson.toString().contains("correctAnswer"));

        ArgumentCaptor<QuizAttemptEntity> attemptCaptor = ArgumentCaptor.forClass(QuizAttemptEntity.class);
        verify(quizAttemptRepository).save(attemptCaptor.capture());
        assertEquals(23, attemptCaptor.getValue().getStudentId());
        assertEquals(5, attemptCaptor.getValue().getQuizId());
        assertEquals(1, attemptCaptor.getValue().getScore());
        assertEquals(2, attemptCaptor.getValue().getTotalQuestions());
        assertEquals(today, attemptCaptor.getValue().getDateTaken());
    }

    @Test
    void attemptsCreatedWithoutTotalQuestionsKeepItUnknown() {
        QuizAttemptEntity attempt = new QuizAttemptEntity(23, 5, 1, LocalDate.now());

        assertNull(attempt.getTotalQuestions());
    }

    @Test
    void questionEntityNeverSerializesCorrectAnswerButStillAcceptsItOnInput() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        QuestionEntity question = new QuestionEntity(5, "Choose an answer", "multiple-choice", "A");
        question.setOptions(List.of("A", "B"));

        JsonNode responseJson = mapper.readTree(mapper.writeValueAsString(question));
        assertFalse(responseJson.has("correctAnswer"));

        QuestionEntity request = mapper.readValue(
                """
                {
                  "quizId": 5,
                  "questionText": "Choose an answer",
                  "type": "multiple-choice",
                  "options": ["A", "B"],
                  "correctAnswer": "A"
                }
                """,
                QuestionEntity.class);
        assertEquals("A", request.getCorrectAnswer());
    }

    @Test
    void rejectsClientSubmittedScore() {
        ObjectMapper mapper = new ObjectMapper();
        String requestJson = """
                {
                  "answers": [{"questionId": 11, "answer": "A"}],
                  "score": 100
                }
                """;

        assertThrows(JsonProcessingException.class,
                () -> mapper.readValue(requestJson, QuizSubmissionRequest.class));
    }

    private QuestionEntity question(int questionId, String correctAnswer) {
        QuestionEntity question = mock(QuestionEntity.class);
        when(question.getQuestionId()).thenReturn(questionId);
        when(question.getOptions()).thenReturn(List.of("A", "B"));
        when(question.getCorrectAnswer()).thenReturn(correctAnswer);
        return question;
    }
}
