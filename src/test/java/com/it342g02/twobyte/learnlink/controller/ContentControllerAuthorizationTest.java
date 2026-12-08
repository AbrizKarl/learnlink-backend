package com.it342g02.twobyte.learnlink.controller;

import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.it342g02.twobyte.learnlink.service.LessonProgressService;
import com.it342g02.twobyte.learnlink.service.QuestionService;
import com.it342g02.twobyte.learnlink.service.QuizGradingService;
import com.it342g02.twobyte.learnlink.service.QuizService;
import com.it342g02.twobyte.learnlink.service.SubjectService;
import com.it342g02.twobyte.learnlink.service.TopicService;

class ContentControllerAuthorizationTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                new SubjectController(mock(SubjectService.class)),
                new TopicController(mock(TopicService.class)),
                new QuizController(mock(QuizService.class), mock(QuizGradingService.class)),
                new QuestionController(mock(QuestionService.class)),
                new LessonProgressController(mock(LessonProgressService.class)))
                .build();
    }

    @Test
    void contentAndProgressEndpointsRejectMissingAuthentication() throws Exception {
        mockMvc.perform(get("/subject/api/getAllSubjects"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/topic/api/getAllTopics"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/quiz/api/getAllQuizzes"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/question/api/getAllQuestions"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/lesson/api/topics/3/completion"))
                .andExpect(status().isUnauthorized());
    }
}
