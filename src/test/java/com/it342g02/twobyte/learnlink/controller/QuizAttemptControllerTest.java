package com.it342g02.twobyte.learnlink.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.it342g02.twobyte.learnlink.service.QuizAttemptService;

class QuizAttemptControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                new QuizAttemptController(org.mockito.Mockito.mock(QuizAttemptService.class)))
                .build();
    }

    @Test
    void genericAttemptCreateUpdateAndDeleteAreDisabled() throws Exception {
        mockMvc.perform(post("/quizAttempt/api/postNewQuizAttempt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"studentId":1,"quizId":2,"score":100,"totalQuestions":1}
                                """))
                .andExpect(status().isMethodNotAllowed());

        mockMvc.perform(put("/quizAttempt/api/putQuizAttempt?id=1"))
                .andExpect(status().isMethodNotAllowed());

        mockMvc.perform(delete("/quizAttempt/api/deleteQuizAttempt/1"))
                .andExpect(status().isMethodNotAllowed());
    }
}
