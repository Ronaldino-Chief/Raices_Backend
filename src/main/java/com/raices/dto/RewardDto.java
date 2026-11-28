package com.raices.dto;

import com.raices.entity.Reward;

public record RewardDto(
        Long id,
        Long placeId,
        String title,
        String description,
        Integer requiredPoints,
        Integer stock,
        Boolean isDemo) {

    public static RewardDto from(Reward entity) {
        return new RewardDto(
                entity.getId(),
                entity.getPlaceId(),
                entity.getTitle(),
                entity.getDescription(),
                entity.getRequiredPoints(),
                entity.getStock(),
                entity.getIsDemo());
    }
}
