package com.raices.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record QuizAnswerRequest(
        @NotNull(message = "selectedOption es obligatorio")
        @Min(value = 0, message = "selectedOption debe ser >= 0")
        Integer selectedOption) {
}
