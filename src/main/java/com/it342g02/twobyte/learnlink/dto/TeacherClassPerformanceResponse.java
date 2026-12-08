package com.it342g02.twobyte.learnlink.dto;

import java.util.List;

public record TeacherClassPerformanceResponse(
        Long classId,
        int gradeLevel,
        String sectionName,
        int studentCount,
        int totalLessons,
        int completedLessons,
        Integer lessonCompletionPercentage,
        long gradedAttemptCount,
        Integer averageQuizPercentage,
        List<QuizPerformanceResponse> quizPerformance) {
}
