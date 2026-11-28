package com.raices.service;

import com.raices.config.RaicesProperties;
import com.raices.dto.CommunityDto;
import com.raices.dto.PlaceDto;
import com.raices.dto.StoryDto;
import com.raices.entity.Place;
import com.raices.entity.PlaceStatus;
import com.raices.entity.Story;
import com.raices.entity.StoryStatus;
import com.raices.exception.ApiException;
import com.raices.repository.CommunityRepository;
import com.raices.repository.PlaceRepository;
import com.raices.repository.StoryRepository;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CatalogService {

    private final CommunityRepository communityRepository;
    private final PlaceRepository placeRepository;
    private final StoryRepository storyRepository;
    private final RaicesProperties properties;

    public CatalogService(
            CommunityRepository communityRepository,
            PlaceRepository placeRepository,
            StoryRepository storyRepository,
            RaicesProperties properties) {
        this.communityRepository = communityRepository;
        this.placeRepository = placeRepository;
        this.storyRepository = storyRepository;
        this.properties = properties;
    }

    public List<CommunityDto> getCommunities() {
        return communityRepository.findAllByOrderByIdAsc().stream()
                .map(CommunityDto::from)
                .toList();
    }

    public List<PlaceDto> getActivePlacesByCommunity(Long communityId) {
        ensureCommunityExists(communityId);
        return findAccessiblePlacesByCommunity(communityId).stream()
                .map(PlaceDto::from)
                .toList();
    }

    public PlaceDto getActivePlace(Long placeId) {
        return PlaceDto.from(getAccessiblePlaceOrThrow(placeId));
    }

    public List<StoryDto> getPublishedStoriesByCommunity(Long communityId) {
        ensureCommunityExists(communityId);
        Set<Long> accessiblePlaceIds = findAccessiblePlacesByCommunity(communityId).stream()
                .map(Place::getId)
                .collect(Collectors.toSet());

        return storyRepository.findByCommunityIdAndStatusOrderByIdAsc(communityId, StoryStatus.PUBLISHED).stream()
                .filter(story -> story.getPlaceId() == null || accessiblePlaceIds.contains(story.getPlaceId()))
                .map(StoryDto::from)
                .toList();
    }

    public List<StoryDto> getPublishedStoriesByPlace(Long placeId) {
        getAccessiblePlaceOrThrow(placeId);
        return storyRepository.findByPlaceIdAndStatusOrderByIdAsc(placeId, StoryStatus.PUBLISHED).stream()
                .map(StoryDto::from)
                .toList();
    }

    public Place getAccessiblePlaceOrThrow(Long placeId) {
        return (properties.isDemoMode()
                ? placeRepository.findByIdAndStatus(placeId, PlaceStatus.ACTIVE)
                : placeRepository.findByIdAndStatusAndIsDemoFalse(placeId, PlaceStatus.ACTIVE))
                .orElseThrow(() -> ApiException.notFound("PLACE_NOT_FOUND", "Lugar no disponible"));
    }

    public List<Place> getAccessiblePlacesByIds(List<Long> placeIds) {
        List<Place> activePlaces = placeRepository.findAllByIdInAndStatus(placeIds, PlaceStatus.ACTIVE);
        if (properties.isDemoMode()) {
            return activePlaces;
        }
        return activePlaces.stream()
                .filter(place -> !Boolean.TRUE.equals(place.getIsDemo()))
                .toList();
    }

    public void ensureCommunityExists(Long communityId) {
        if (!communityRepository.existsById(communityId)) {
            throw ApiException.notFound("COMMUNITY_NOT_FOUND", "Comunidad no encontrada");
        }
    }

    private List<Place> findAccessiblePlacesByCommunity(Long communityId) {
        if (properties.isDemoMode()) {
            return placeRepository.findByCommunityIdAndStatusOrderByIdAsc(communityId, PlaceStatus.ACTIVE);
        }
        return placeRepository.findByCommunityIdAndStatusAndIsDemoFalseOrderByIdAsc(communityId, PlaceStatus.ACTIVE);
    }
}
