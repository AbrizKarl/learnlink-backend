package com.it342g02.twobyte.learnlink.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.it342g02.twobyte.learnlink.dto.QuizRequest;
import com.it342g02.twobyte.learnlink.dto.QuizResponse;
import com.it342g02.twobyte.learnlink.dto.TopicResponse;
import com.it342g02.twobyte.learnlink.entity.QuizEntity;
import com.it342g02.twobyte.learnlink.repository.QuizRepository;

class QuizServiceTest {

    private final QuizRepository quizRepository = mock(QuizRepository.class);
    private final TopicService topicService = mock(TopicService.class);
    private final QuizService service = new QuizService(quizRepository, topicService);

    @Test
    void postQuizRequiresTeacherOwnedTopic() {
        when(topicService.getTopicForTeacher(4, 11L))
                .thenReturn(new TopicResponse(4, 2, "Lesson", "Content"));
        when(quizRepository.save(any(QuizEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        QuizResponse response = service.postQuiz(new QuizRequest(4, " Quiz 1 ", 60), 11L);

        org.mockito.ArgumentCaptor<QuizEntity> captor =
                org.mockito.ArgumentCaptor.forClass(QuizEntity.class);
        verify(topicService).getTopicForTeacher(4, 11L);
        verify(quizRepository).save(captor.capture());
        assertEquals(4, captor.getValue().getTopicId());
        assertEquals("Quiz 1", response.title());
        assertEquals(60, response.passingScore());
    }

    @Test
    void studentGetsQuizzesOnlyForVisibleTopics() {
        when(topicService.getAllTopics(21L))
                .thenReturn(List.of(new TopicResponse(7, 2, "Lesson", "Content")));
        QuizEntity quiz = quiz(31, 7, "Quiz");
        when(quizRepository.findAllByTopicIdIn(List.of(7))).thenReturn(List.of(quiz));

        List<QuizResponse> quizzes = service.getAllQuizzes(21L);

        assertEquals(1, quizzes.size());
        assertEquals(31, quizzes.get(0).quizId());
        assertEquals(7, quizzes.get(0).topicId());
    }

    @Test
    void teacherCannotUpdateQuizOwnedByAnotherTeacher() {
        QuizEntity quiz = quiz(41, 8, "Quiz");
        when(quizRepository.findById(41)).thenReturn(Optional.of(quiz));
        when(topicService.getTopicForTeacher(8, 51L))
                .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.putQuiz(41, new QuizRequest(8, "Changed", 50), 51L));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(quizRepository, never()).save(any(QuizEntity.class));
    }

    @Test
    void rejectsPassingScoreOutsidePercentageRange() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.postQuiz(new QuizRequest(4, "Quiz", 101), 61L));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(quizRepository, never()).save(any(QuizEntity.class));
    }

    private QuizEntity quiz(int quizId, int topicId, String title) {
        QuizEntity quiz = mock(QuizEntity.class);
        when(quiz.getQuizId()).thenReturn(quizId);
        when(quiz.getTopicId()).thenReturn(topicId);
        when(quiz.getTitle()).thenReturn(title);
        when(quiz.getPassingScore()).thenReturn(60);
        return quiz;
    }
}
