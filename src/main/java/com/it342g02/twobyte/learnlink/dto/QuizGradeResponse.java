package com.it342g02.twobyte.learnlink.dto;

import java.util.List;

public record QuizGradeResponse(
        int quizId,
        int score,
        int totalQuestions,
        int percentage,
        boolean passed,
        List<AnswerFeedback> feedback) {

    public record AnswerFeedback(int questionId, boolean correct, String message) {
    }
}
