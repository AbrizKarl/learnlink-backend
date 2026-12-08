package com.it342g02.twobyte.learnlink.controller;

import jakarta.validation.constraints.Positive;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.it342g02.twobyte.learnlink.dto.AuthResponse;
import com.it342g02.twobyte.learnlink.dto.LessonProgressResponse;
import com.it342g02.twobyte.learnlink.service.LessonProgressService;

@RestController
@RequestMapping("/lesson/api")
public class LessonProgressController {

    private final LessonProgressService lessonProgressService;

    public LessonProgressController(LessonProgressService lessonProgressService) {
        this.lessonProgressService = lessonProgressService;
    }

    @PutMapping("/topics/{topicId}/completion")
    public LessonProgressResponse markTopicCompleted(
            @PathVariable @Positive int topicId,
            Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof AuthResponse user)
                || user.userId() == null
                || user.userId() <= 0) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }
        if (!"Student".equals(user.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only students can update lesson progress.");
        }
        return lessonProgressService.markTopicCompleted(user.userId(), topicId);
    }
}
