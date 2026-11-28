package com.raices.dto;

import java.util.List;

public record PassportDto(
        long totalEarnedPoints,
        long availablePoints,
        List<Long> visitedPlaceIds,
        long completedRoutes,
        PassportLevel level) {
}
