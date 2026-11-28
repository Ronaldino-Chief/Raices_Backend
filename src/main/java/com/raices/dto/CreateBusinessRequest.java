package com.raices.dto;

import com.raices.entity.BusinessRequestCategory;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateBusinessRequest(
        @NotNull(message = "communityId es obligatorio")
        Long communityId,
        @NotBlank(message = "El nombre del emprendimiento es obligatorio")
        @Size(max = 150, message = "El nombre no debe exceder 150 caracteres")
        String name,
        @NotNull(message = "La categoría es obligatoria")
        BusinessRequestCategory category,
        @NotBlank(message = "La descripción es obligatoria")
        String description,
        @NotBlank(message = "El contacto es obligatorio")
        @Size(max = 200, message = "El contacto no debe exceder 200 caracteres")
        String contact,
        @DecimalMin(value = "-90.0", message = "latitude debe estar entre -90 y 90")
        @DecimalMax(value = "90.0", message = "latitude debe estar entre -90 y 90")
        Double latitude,
        @DecimalMin(value = "-180.0", message = "longitude debe estar entre -180 y 180")
        @DecimalMax(value = "180.0", message = "longitude debe estar entre -180 y 180")
        Double longitude) {
}
