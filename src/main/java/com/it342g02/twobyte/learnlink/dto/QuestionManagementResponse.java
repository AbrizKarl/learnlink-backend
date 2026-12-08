package com.it342g02.twobyte.learnlink.dto;

import java.util.List;

public record QuestionManagementResponse(
        int questionId,
        int quizId,
        String questionText,
        String type,
        List<String> options,
        String correctAnswer) {
}
