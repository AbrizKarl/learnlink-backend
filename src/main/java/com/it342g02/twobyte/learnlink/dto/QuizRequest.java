package com.it342g02.twobyte.learnlink.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record QuizRequest(
        @NotNull @Positive Integer topicId,
        @NotBlank @Size(max = 255) String title,
        @NotNull @Min(0) @Max(100) Integer passingScore) {
}
