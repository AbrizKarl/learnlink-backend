package com.it342g02.twobyte.learnlink.dto;

public record AvailableStudentResponse(
        Long studentId,
        String studentName,
        String email) {
}
