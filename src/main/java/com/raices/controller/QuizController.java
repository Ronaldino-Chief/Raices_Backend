package com.raices.controller;

import com.raices.config.CurrentTouristId;
import com.raices.config.RequireTouristAuth;
import com.raices.dto.QuizAnswerRequest;
import com.raices.dto.QuizDto;
import com.raices.dto.QuizResultDto;
import com.raices.service.QuizService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequireTouristAuth
public class QuizController {

    private final QuizService quizService;

    public QuizController(QuizService quizService) {
        this.quizService = quizService;
    }

    @GetMapping("/places/{id}/quizzes")
    public List<QuizDto> getQuizzesByPlace(@PathVariable Long id) {
        return quizService.getQuizzesByPlace(id);
    }

    @PostMapping("/quizzes/{id}/answer")
    public QuizResultDto answerQuiz(
            @CurrentTouristId Long touristId,
            @PathVariable Long id,
            @Valid @RequestBody QuizAnswerRequest request) {
        return quizService.answerQuiz(touristId, id, request);
    }
}
