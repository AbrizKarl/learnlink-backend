package com.it342g02.twobyte.learnlink.dto;

public record StudentEnrollmentResponse(
        Long studentId,
        String studentName,
        Long classId,
        Integer gradeLevel,
        String sectionName) {
}
