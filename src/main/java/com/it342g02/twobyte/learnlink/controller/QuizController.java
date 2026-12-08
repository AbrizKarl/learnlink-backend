package com.it342g02.twobyte.learnlink.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.it342g02.twobyte.learnlink.dto.AuthResponse;
import com.it342g02.twobyte.learnlink.dto.QuizAttemptResponse;
import com.it342g02.twobyte.learnlink.dto.QuizGradeResponse;
import com.it342g02.twobyte.learnlink.dto.QuizRequest;
import com.it342g02.twobyte.learnlink.dto.QuizResponse;
import com.it342g02.twobyte.learnlink.dto.QuizSubmissionRequest;
import com.it342g02.twobyte.learnlink.service.QuizGradingService;
import com.it342g02.twobyte.learnlink.service.QuizService;

@RestController
@RequestMapping("/quiz/api")
public class QuizController {

    private static final String TEACHER = "Teacher";
    private static final String STUDENT = "Student";

    private final QuizService quizService;
    private final QuizGradingService quizGradingService;

    public QuizController(QuizService quizService, QuizGradingService quizGradingService) {
        this.quizService = quizService;
        this.quizGradingService = quizGradingService;
    }

    @GetMapping("/printAuthor")
    public String printAuthor() {
        return "Amoguis, Philma Jenica B.";
    }

    @PostMapping("/postNewQuiz")
    @ResponseStatus(HttpStatus.CREATED)
    public QuizResponse postQuiz(
            @Valid @RequestBody QuizRequest quiz,
            Authentication authentication) {
        AuthResponse teacher = requireRole(authentication, TEACHER);
        return quizService.postQuiz(quiz, teacher.userId());
    }

    @GetMapping("/getAllQuizzes")
    public List<QuizResponse> getAllQuizzes(Authentication authentication) {
        AuthResponse user = requireAuthenticatedUser(authentication);
        return quizService.getAllQuizzes(user.userId());
    }

    @PostMapping("/{quizId}/grade")
    public QuizGradeResponse gradeQuiz(
            @PathVariable int quizId,
            @Valid @RequestBody QuizSubmissionRequest request,
            Authentication authentication) {
        AuthResponse student = requireRole(authentication, STUDENT);
        Long userId = student.userId();
        if (userId < Integer.MIN_VALUE || userId > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Student ID is outside the supported range.");
        }
        return quizGradingService.gradeQuiz(quizId, userId.intValue(), request);
    }

    @GetMapping("/my-attempts")
    public List<QuizAttemptResponse> getMyAttempts(Authentication authentication) {
        AuthResponse student = requireRole(authentication, STUDENT);
        Long userId = student.userId();
        if (userId < Integer.MIN_VALUE || userId > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Student ID is outside the supported range.");
        }
        return quizGradingService.getStudentAttempts(userId.intValue());
    }

    @PutMapping("/putQuiz")
    public QuizResponse putQuiz(
            @RequestParam int id,
            @Valid @RequestBody QuizRequest newDetails,
            Authentication authentication) {
        AuthResponse teacher = requireRole(authentication, TEACHER);
        return quizService.putQuiz(id, newDetails, teacher.userId());
    }

    @DeleteMapping("/deleteQuiz/{id}")
    public String deleteQuiz(@PathVariable int id, Authentication authentication) {
        AuthResponse teacher = requireRole(authentication, TEACHER);
        return quizService.deleteQuiz(id, teacher.userId());
    }

    private AuthResponse requireRole(Authentication authentication, String expectedRole) {
        AuthResponse user = requireAuthenticatedUser(authentication);
        if (!expectedRole.equals(user.role())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "This operation requires the " + expectedRole + " role.");
        }
        return user;
    }

    private AuthResponse requireAuthenticatedUser(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof AuthResponse user)
                || user.userId() == null
                || user.userId() <= 0) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }
        if (!TEACHER.equals(user.role()) && !STUDENT.equals(user.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Unsupported account role.");
        }
        return user;
    }
}
