package com.it342g02.twobyte.learnlink.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public class QuizSubmissionRequest {

    @NotEmpty
    @Valid
    private List<SubmittedAnswer> answers;

    public List<SubmittedAnswer> getAnswers() {
        return answers;
    }

    public void setAnswers(List<SubmittedAnswer> answers) {
        this.answers = answers;
    }

    @JsonAnySetter
    public void rejectUnexpectedField(String name, Object value) {
        throw new IllegalArgumentException("Unexpected field: " + name);
    }

    public record SubmittedAnswer(
            @NotNull Integer questionId,
            @NotBlank String answer) {
    }
}
