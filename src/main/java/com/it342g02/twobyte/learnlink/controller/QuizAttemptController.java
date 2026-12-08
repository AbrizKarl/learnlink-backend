package com.it342g02.twobyte.learnlink.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.it342g02.twobyte.learnlink.dto.AuthResponse;
import com.it342g02.twobyte.learnlink.dto.QuizAttemptResponse;
import com.it342g02.twobyte.learnlink.service.QuizAttemptService;

@RestController
@RequestMapping("/quizAttempt/api")
public class QuizAttemptController {

    private final QuizAttemptService quizAttemptService;

    public QuizAttemptController(QuizAttemptService quizAttemptService) {
        this.quizAttemptService = quizAttemptService;
    }

    @PostMapping("/postNewQuizAttempt")
    public void postQuizAttempt() {
        throw attemptsAreGradingOnly();
    }

    @GetMapping("/getAllQuizAttempts")
    public List<QuizAttemptResponse> getAllQuizAttempts(Authentication authentication) {
        AuthResponse user = requireAuthenticatedUser(authentication);
        return quizAttemptService.getAttemptsForUser(user.userId());
    }

    @PutMapping("/putQuizAttempt")
    public void putQuizAttempt(@RequestParam int id) {
        throw attemptsAreGradingOnly();
    }

    @DeleteMapping("/deleteQuizAttempt/{id}")
    public void deleteQuizAttempt(@PathVariable int id) {
        throw attemptsAreGradingOnly();
    }

    private ResponseStatusException attemptsAreGradingOnly() {
        return new ResponseStatusException(
                HttpStatus.METHOD_NOT_ALLOWED,
                "Quiz attempts can only be created by the server-side grading endpoint.");
    }

    private AuthResponse requireAuthenticatedUser(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof AuthResponse user)
                || user.userId() == null
                || user.userId() <= 0) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }
        return user;
    }
}
