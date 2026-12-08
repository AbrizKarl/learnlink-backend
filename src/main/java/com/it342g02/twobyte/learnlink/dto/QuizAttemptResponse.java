package com.it342g02.twobyte.learnlink.dto;

import java.time.LocalDate;

public record QuizAttemptResponse(
        int attemptId,
        int studentId,
        int quizId,
        int score,
        Integer totalQuestions,
        LocalDate dateTaken) {
}
