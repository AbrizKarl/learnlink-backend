package com.it342g02.twobyte.learnlink.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AssignSubjectRequest(
        @NotNull @Positive Integer subjectId) {
}
