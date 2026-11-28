package com.raices.dto;

import com.raices.entity.Community;

public record CommunityDto(
        Long id,
        String name,
        String description,
        String imageUrl) {

    public static CommunityDto from(Community entity) {
        return new CommunityDto(entity.getId(), entity.getName(), entity.getDescription(), entity.getImageUrl());
    }
}
