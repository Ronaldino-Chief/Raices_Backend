package com.raices.dto;

import com.raices.entity.Place;
import com.raices.entity.PlaceCategory;
import com.raices.entity.PlaceStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record PlaceDto(
        Long id,
        Long communityId,
        String name,
        PlaceCategory category,
        String description,
        Double latitude,
        Double longitude,
        String imageUrl,
        String openingHours,
        Integer visitDurationMinutes,
        BigDecimal estimatedCost,
        Integer visitPoints,
        Boolean rewardEligible,
        PlaceStatus status,
        Boolean isDemo,
        String sourceUrl,
        Instant verifiedAt) {

    public static PlaceDto from(Place entity) {
        return new PlaceDto(
                entity.getId(),
                entity.getCommunityId(),
                entity.getName(),
                entity.getCategory(),
                entity.getDescription(),
                entity.getLatitude(),
                entity.getLongitude(),
                entity.getImageUrl(),
                entity.getOpeningHours(),
                entity.getVisitDurationMinutes(),
                entity.getEstimatedCost(),
                entity.getVisitPoints(),
                entity.getRewardEligible(),
                entity.getStatus(),
                entity.getIsDemo(),
                entity.getSourceUrl(),
                entity.getVerifiedAt());
    }
}
