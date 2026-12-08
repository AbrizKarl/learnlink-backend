package com.it342g02.twobyte.learnlink.dto;

public record ClassResponse(
        Long classId,
        Integer gradeLevel,
        String sectionName,
        Long teacherId,
        String teacherName) {
}
