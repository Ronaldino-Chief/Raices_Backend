package com.raices.dto;

import com.raices.entity.Story;

public record StoryDto(
        Long id,
        Long communityId,
        Long placeId,
        String title,
        String content,
        String source,
        String imageUrl) {

    public static StoryDto from(Story entity) {
        return new StoryDto(
                entity.getId(),
                entity.getCommunityId(),
                entity.getPlaceId(),
                entity.getTitle(),
                entity.getContent(),
                entity.getSource(),
                entity.getImageUrl());
    }
}
