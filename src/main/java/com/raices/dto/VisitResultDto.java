package com.raices.dto;

public record VisitResultDto(
        Long visitId,
        Long placeId,
        int earnedPoints,
        long totalPoints,
        long availablePoints,
        boolean stampUnlocked,
        boolean alreadyVisited) {
}
