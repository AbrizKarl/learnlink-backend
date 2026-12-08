package com.it342g02.twobyte.learnlink.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record QuestionRequest(
        @NotNull @Positive Integer quizId,
        @NotBlank @Size(max = 255) String questionText,
        @NotBlank @Size(max = 64) String type,
        @NotEmpty @Size(min = 2) List<@NotBlank @Size(max = 500) String> options,
        @NotBlank @Size(max = 255) String correctAnswer) {
}
