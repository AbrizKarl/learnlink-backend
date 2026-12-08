package com.it342g02.twobyte.learnlink.dto;

import java.time.Instant;

public record LessonProgressResponse(
        int topicId,
        boolean completed,
        Instant completedAt) {
}
