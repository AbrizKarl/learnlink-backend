package com.it342g02.twobyte.learnlink.dto;

import java.util.List;

public record StudentDashboardResponse(
        StudentEnrollmentResponse enrollment,
        int totalLessons,
        int completedLessons,
        Integer lessonCompletionPercentage,
        List<StudentLessonResponse> lessons,
        List<QuizAttemptResponse> quizAttempts) {
}
