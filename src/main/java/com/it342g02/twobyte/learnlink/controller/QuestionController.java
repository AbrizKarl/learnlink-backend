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
import com.it342g02.twobyte.learnlink.dto.QuestionManagementResponse;
import com.it342g02.twobyte.learnlink.dto.QuestionRequest;
import com.it342g02.twobyte.learnlink.dto.StudentQuestionResponse;
import com.it342g02.twobyte.learnlink.service.QuestionService;

@RestController
@RequestMapping("/question/api")
public class QuestionController {

    private static final String TEACHER = "Teacher";
    private static final String STUDENT = "Student";

    private final QuestionService questionService;

    public QuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    @PostMapping("/postNewQuestion")
    @ResponseStatus(HttpStatus.CREATED)
    public StudentQuestionResponse postQuestion(
            @Valid @RequestBody QuestionRequest question,
            Authentication authentication) {
        AuthResponse teacher = requireRole(authentication, TEACHER);
        return questionService.postQuestion(question, teacher.userId());
    }

    @GetMapping("/getAllQuestions")
    public List<StudentQuestionResponse> getAllQuestions(Authentication authentication) {
        AuthResponse user = requireAuthenticatedUser(authentication);
        return questionService.getAllQuestions(user.userId());
    }

    @GetMapping("/quiz/{quizId}")
    public List<StudentQuestionResponse> getQuestionsForQuiz(
            @PathVariable int quizId,
            Authentication authentication) {
        AuthResponse student = requireRole(authentication, STUDENT);
        return questionService.getStudentQuestionsForQuiz(quizId, student.userId());
    }

    @GetMapping("/quiz/{quizId}/manage")
    public List<QuestionManagementResponse> getQuestionsForTeacher(
            @PathVariable int quizId,
            Authentication authentication) {
        AuthResponse teacher = requireRole(authentication, TEACHER);
        return questionService.getTeacherQuestionsForQuiz(quizId, teacher.userId());
    }

    @PutMapping("/putQuestion")
    public StudentQuestionResponse putQuestion(
            @RequestParam int id,
            @Valid @RequestBody QuestionRequest newQuestion,
            Authentication authentication) {
        AuthResponse teacher = requireRole(authentication, TEACHER);
        return questionService.putQuestion(id, newQuestion, teacher.userId());
    }

    @DeleteMapping("/deleteQuestion/{id}")
    public String deleteQuestion(@PathVariable int id, Authentication authentication) {
        AuthResponse teacher = requireRole(authentication, TEACHER);
        return questionService.deleteQuestion(id, teacher.userId());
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
