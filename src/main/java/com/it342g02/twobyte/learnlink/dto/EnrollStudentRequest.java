package com.it342g02.twobyte.learnlink.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record EnrollStudentRequest(
        @NotNull @Positive Long studentId) {
}
