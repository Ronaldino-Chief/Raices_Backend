package com.raices.controller;

import com.raices.dto.CommunityDto;
import com.raices.dto.PlaceDto;
import com.raices.dto.StoryDto;
import com.raices.service.CatalogService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/communities")
    public List<CommunityDto> getCommunities() {
        return catalogService.getCommunities();
    }

    @GetMapping("/communities/{id}/places")
    public List<PlaceDto> getPlacesByCommunity(@PathVariable Long id) {
        return catalogService.getActivePlacesByCommunity(id);
    }

    @GetMapping("/places/{id}")
    public PlaceDto getPlace(@PathVariable Long id) {
        return catalogService.getActivePlace(id);
    }

    @GetMapping("/communities/{id}/stories")
    public List<StoryDto> getStoriesByCommunity(@PathVariable Long id) {
        return catalogService.getPublishedStoriesByCommunity(id);
    }

    @GetMapping("/places/{id}/stories")
    public List<StoryDto> getStoriesByPlace(@PathVariable Long id) {
        return catalogService.getPublishedStoriesByPlace(id);
    }
}
