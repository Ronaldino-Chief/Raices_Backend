package com.raices.dto;

import com.raices.entity.TransportMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateRouteRequest(
        @NotBlank(message = "El nombre de la ruta es obligatorio")
        @Size(max = 150, message = "El nombre de la ruta no debe exceder 150 caracteres")
        String name,
        @NotEmpty(message = "La ruta debe tener al menos una parada")
        @Size(min = 1, max = 20, message = "La ruta debe tener entre 1 y 20 paradas")
        List<@NotNull(message = "Cada parada debe tener un placeId válido") Long> placeIds,
        @NotNull(message = "El modo de transporte es obligatorio")
        TransportMode transportMode) {
}
