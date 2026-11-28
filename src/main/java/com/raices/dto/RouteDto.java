package com.raices.dto;

import com.raices.entity.RouteStatus;
import com.raices.entity.TouristRoute;
import com.raices.entity.TransportMode;
import java.util.List;

public record RouteDto(
        Long id,
        Long communityId,
        String name,
        List<Long> placeIds,
        TransportMode transportMode,
        RouteStatus status) {

    public static RouteDto from(TouristRoute route, List<Long> placeIds) {
        return new RouteDto(
                route.getId(),
                route.getCommunityId(),
                route.getName(),
                placeIds,
                route.getTransportMode(),
                route.getStatus());
    }
}
