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
import com.it342g02.twobyte.learnlink.dto.TopicRequest;
import com.it342g02.twobyte.learnlink.dto.TopicResponse;
import com.it342g02.twobyte.learnlink.service.TopicService;

@RestController
@RequestMapping("/topic/api")
public class TopicController {

    private final TopicService topicService;

    public TopicController(TopicService topicService) {
        this.topicService = topicService;
    }

    @GetMapping("/printAuthor")
    public String printAuthor() {
        return "Karl Andrei B. Abriz";
    }

    @PostMapping("/postNewTopic")
    @ResponseStatus(HttpStatus.CREATED)
    public TopicResponse postTopic(
            @Valid @RequestBody TopicRequest topic,
            Authentication authentication) {
        AuthResponse teacher = requireTeacher(authentication);
        return topicService.postTopic(topic, teacher.userId());
    }

    @GetMapping("/getAllTopics")
    public List<TopicResponse> getAllTopics(Authentication authentication) {
        AuthResponse user = requireAuthenticatedUser(authentication);
        return topicService.getAllTopics(user.userId());
    }

    @PutMapping("/putTopic")
    public TopicResponse putTopic(
            @RequestParam int id,
            @Valid @RequestBody TopicRequest newDetails,
            Authentication authentication) {
        AuthResponse teacher = requireTeacher(authentication);
        return topicService.putTopic(id, newDetails, teacher.userId());
    }

    @DeleteMapping("/deleteTopic/{id}")
    public String deleteTopic(@PathVariable int id, Authentication authentication) {
        AuthResponse teacher = requireTeacher(authentication);
        return topicService.deleteTopic(id, teacher.userId());
    }

    private AuthResponse requireTeacher(Authentication authentication) {
        AuthResponse user = requireAuthenticatedUser(authentication);
        if (!"Teacher".equals(user.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only teachers can manage lessons.");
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
