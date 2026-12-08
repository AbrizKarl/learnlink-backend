package com.it342g02.twobyte.learnlink.dto;

import java.time.Instant;

public record StudentLessonResponse(
        int topicId,
        String title,
        String subjectName,
        boolean completed,
        Instant completedAt) {
}
