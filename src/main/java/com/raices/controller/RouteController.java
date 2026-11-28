package com.raices.controller;

import com.raices.config.CurrentTouristId;
import com.raices.config.RequireTouristAuth;
import com.raices.dto.CreateRouteRequest;
import com.raices.dto.RouteCompletionDto;
import com.raices.dto.RouteDto;
import com.raices.service.RouteService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/routes")
@RequireTouristAuth
public class RouteController {

    private final RouteService routeService;

    public RouteController(RouteService routeService) {
        this.routeService = routeService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RouteDto createRoute(
            @CurrentTouristId Long touristId,
            @Valid @RequestBody CreateRouteRequest request) {
        return routeService.createRoute(touristId, request);
    }

    @GetMapping
    public List<RouteDto> getRoutes(@CurrentTouristId Long touristId) {
        return routeService.getRoutes(touristId);
    }

    @PostMapping("/{id}/start")
    public RouteDto startRoute(@CurrentTouristId Long touristId, @PathVariable Long id) {
        return routeService.startRoute(touristId, id);
    }

    @PostMapping("/{id}/complete")
    public RouteCompletionDto completeRoute(@CurrentTouristId Long touristId, @PathVariable Long id) {
        return routeService.completeRoute(touristId, id);
    }
}
