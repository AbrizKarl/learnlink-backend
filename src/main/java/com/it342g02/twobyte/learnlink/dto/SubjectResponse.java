package com.it342g02.twobyte.learnlink.dto;

public record SubjectResponse(
        int subjectId,
        int teacherId,
        String name,
        int gradeLevel) {
}
