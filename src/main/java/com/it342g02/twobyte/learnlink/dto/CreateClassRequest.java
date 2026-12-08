package com.it342g02.twobyte.learnlink.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateClassRequest(
        @NotNull @Positive Integer gradeLevel,
        @NotBlank @Size(max = 64) String sectionName) {
}
