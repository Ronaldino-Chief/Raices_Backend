package com.raices.dto;

import com.raices.entity.Quiz;
import java.util.List;

public record QuizDto(
        Long id,
        Long placeId,
        String question,
        List<String> options) {

    public static QuizDto from(Quiz entity) {
        return new QuizDto(entity.getId(), entity.getPlaceId(), entity.getQuestion(), entity.getOptions());
    }
}
