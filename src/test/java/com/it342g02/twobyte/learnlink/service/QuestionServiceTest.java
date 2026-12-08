package com.it342g02.twobyte.learnlink.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.it342g02.twobyte.learnlink.dto.QuestionManagementResponse;
import com.it342g02.twobyte.learnlink.dto.QuestionRequest;
import com.it342g02.twobyte.learnlink.dto.StudentQuestionResponse;
import com.it342g02.twobyte.learnlink.entity.QuestionEntity;
import com.it342g02.twobyte.learnlink.entity.QuizEntity;
import com.it342g02.twobyte.learnlink.repository.QuestionRepository;

class QuestionServiceTest {

    private final QuestionRepository questionRepository = mock(QuestionRepository.class);
    private final QuizService quizService = mock(QuizService.class);
    private final QuestionService service = new QuestionService(questionRepository, quizService);

    @Test
    void teacherCanCreateQuestionOnlyForOwnedQuiz() {
        when(quizService.requireTeacherQuiz(7, 11L)).thenReturn(mock(QuizEntity.class));
        when(questionRepository.save(any(QuestionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        StudentQuestionResponse response = service.postQuestion(
                new QuestionRequest(7, "Why did it happen?", "multiple-choice",
                        List.of("Because", "So"), "Because"),
                11L);

        org.mockito.ArgumentCaptor<QuestionEntity> captor =
                org.mockito.ArgumentCaptor.forClass(QuestionEntity.class);
        verify(quizService).requireTeacherQuiz(7, 11L);
        verify(questionRepository).save(captor.capture());
        assertEquals("Because", captor.getValue().getCorrectAnswer());
        assertEquals(List.of("Because", "So"), response.options());
    }

    @Test
    void studentQuestionResponseDoesNotExposeCorrectAnswer() throws Exception {
        QuestionEntity question = question(4, 7, "What happened?", List.of("A", "B"), "A");
        when(quizService.requireStudentQuiz(7, 21L)).thenReturn(mock(QuizEntity.class));
        when(questionRepository.findAllByQuizId(7)).thenReturn(List.of(question));

        List<StudentQuestionResponse> response = service.getStudentQuestionsForQuiz(7, 21L);
        JsonNode json = new ObjectMapper().readTree(new ObjectMapper().writeValueAsString(response.get(0)));

        assertFalse(json.has("correctAnswer"));
        assertEquals(List.of("A", "B"), response.get(0).options());
    }

    @Test
    void teacherManagementResponseIncludesAnswerKeyOnlyForOwnedQuiz() {
        QuestionEntity question = question(5, 8, "Choose", List.of("A", "B"), "B");
        when(quizService.requireTeacherQuiz(8, 31L)).thenReturn(mock(QuizEntity.class));
        when(questionRepository.findAllByQuizId(8)).thenReturn(List.of(question));

        List<QuestionManagementResponse> response = service.getTeacherQuestionsForQuiz(8, 31L);

        assertEquals("B", response.get(0).correctAnswer());
    }

    @Test
    void teacherCannotMoveQuestionFromAnotherTeachersQuiz() {
        QuestionEntity existing = question(6, 9, "Question", List.of("A", "B"), "A");
        when(questionRepository.findById(6)).thenReturn(Optional.of(existing));
        when(quizService.requireTeacherQuiz(9, 41L))
                .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.putQuestion(
                        6,
                        new QuestionRequest(9, "Changed", "multiple-choice", List.of("A", "B"), "A"),
                        41L));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(questionRepository, never()).save(any(QuestionEntity.class));
    }

    @Test
    void rejectsDuplicateQuestionOptions() {
        when(quizService.requireTeacherQuiz(10, 51L)).thenReturn(mock(QuizEntity.class));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.postQuestion(
                        new QuestionRequest(10, "Question", "multiple-choice", List.of("A", " a "), "A"),
                        51L));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(questionRepository, never()).save(any(QuestionEntity.class));
    }

    private QuestionEntity question(
            int questionId,
            int quizId,
            String text,
            List<String> options,
            String correctAnswer) {
        QuestionEntity question = mock(QuestionEntity.class);
        when(question.getQuestionId()).thenReturn(questionId);
        when(question.getQuizId()).thenReturn(quizId);
        when(question.getQuestionText()).thenReturn(text);
        when(question.getType()).thenReturn("multiple-choice");
        when(question.getOptions()).thenReturn(options);
        when(question.getCorrectAnswer()).thenReturn(correctAnswer);
        return question;
    }
}
