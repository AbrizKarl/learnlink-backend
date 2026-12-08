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
import com.it342g02.twobyte.learnlink.dto.SubjectRequest;
import com.it342g02.twobyte.learnlink.dto.SubjectResponse;
import com.it342g02.twobyte.learnlink.service.SubjectService;

@RestController
@RequestMapping("/subject/api")
public class SubjectController {

    private final SubjectService subjectService;

    public SubjectController(SubjectService subjectService) {
        this.subjectService = subjectService;
    }

    @PostMapping("/postNewSubject")
    @ResponseStatus(HttpStatus.CREATED)
    public SubjectResponse postSubject(
            @Valid @RequestBody SubjectRequest subject,
            Authentication authentication) {
        AuthResponse teacher = requireTeacher(authentication);
        return subjectService.postSubject(subject, teacher.userId());
    }

    @GetMapping("/getAllSubjects")
    public List<SubjectResponse> getAllSubjects(Authentication authentication) {
        AuthResponse user = requireAuthenticatedUser(authentication);
        return subjectService.getAllSubjects(user.userId());
    }

    @PutMapping("/putSubject")
    public SubjectResponse putSubject(
            @RequestParam int id,
            @Valid @RequestBody SubjectRequest newSubject,
            Authentication authentication) {
        AuthResponse teacher = requireTeacher(authentication);
        return subjectService.putSubject(id, newSubject, teacher.userId());
    }

    @DeleteMapping("/deleteSubject/{id}")
    public String deleteSubject(@PathVariable int id, Authentication authentication) {
        AuthResponse teacher = requireTeacher(authentication);
        return subjectService.deleteSubject(id, teacher.userId());
    }

    private AuthResponse requireTeacher(Authentication authentication) {
        AuthResponse user = requireAuthenticatedUser(authentication);
        if (!"Teacher".equals(user.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only teachers can manage subjects.");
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
        if (!"Teacher".equals(user.role()) && !"Student".equals(user.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Unsupported account role.");
        }
        return user;
    }
}
