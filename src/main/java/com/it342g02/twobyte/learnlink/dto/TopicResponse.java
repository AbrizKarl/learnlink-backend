package com.it342g02.twobyte.learnlink.dto;

public record TopicResponse(
        int topicId,
        int subjectId,
        String title,
        String lessonContent) {
}
