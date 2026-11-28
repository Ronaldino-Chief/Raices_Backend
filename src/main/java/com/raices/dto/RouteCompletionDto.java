package com.raices.dto;

public record RouteCompletionDto(
        RouteDto route,
        int earnedPoints,
        long availablePoints) {
}
