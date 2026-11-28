package com.raices.dto;

public record QuizResultDto(
        boolean correct,
        Integer correctOption,
        String explanation,
        int earnedPoints,
        long availablePoints) {
}
