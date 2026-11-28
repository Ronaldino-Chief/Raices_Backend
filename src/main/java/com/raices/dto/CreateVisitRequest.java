package com.raices.dto;

import com.raices.entity.VerificationMethod;
import jakarta.validation.constraints.NotNull;

public record CreateVisitRequest(
        @NotNull(message = "placeId es obligatorio")
        Long placeId,
        @NotNull(message = "verificationMethod es obligatorio")
        VerificationMethod verificationMethod) {
}
