package com.it342g02.twobyte.learnlink.dto;

import java.util.List;

public record StudentQuestionResponse(
        int questionId,
        int quizId,
        String questionText,
        String type,
        List<String> options) {
}
