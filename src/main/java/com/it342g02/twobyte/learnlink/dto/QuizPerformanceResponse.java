package com.it342g02.twobyte.learnlink.dto;

public record QuizPerformanceResponse(
        int quizId,
        String quizTitle,
        Integer averagePercentage,
        long gradedAttemptCount) {
}
