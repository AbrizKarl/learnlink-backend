package com.it342g02.twobyte.learnlink.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record SubjectRequest(
        @NotBlank @Size(max = 255) String name,
        @NotNull @Positive Integer gradeLevel) {
}
