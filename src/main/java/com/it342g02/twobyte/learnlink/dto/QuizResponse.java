package com.it342g02.twobyte.learnlink.dto;

public record QuizResponse(
        int quizId,
        int topicId,
        String title,
        int passingScore) {
}
