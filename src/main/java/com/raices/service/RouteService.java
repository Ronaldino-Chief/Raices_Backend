package com.raices.service;

import com.raices.dto.CreateRouteRequest;
import com.raices.dto.RouteCompletionDto;
import com.raices.dto.RouteDto;
import com.raices.entity.Place;
import com.raices.entity.PointTransactionKind;
import com.raices.entity.RouteStatus;
import com.raices.entity.RouteStop;
import com.raices.entity.TouristRoute;
import com.raices.exception.ApiException;
import com.raices.repository.RouteStopRepository;
import com.raices.repository.TouristRouteRepository;
import com.raices.repository.VisitRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RouteService {

    private static final int ROUTE_BONUS_POINTS = 20;

    private final TouristRouteRepository routeRepository;
    private final RouteStopRepository stopRepository;
    private final VisitRepository visitRepository;
    private final CatalogService catalogService;
    private final PointLedgerService pointLedgerService;

    public RouteService(
            TouristRouteRepository routeRepository,
            RouteStopRepository stopRepository,
            VisitRepository visitRepository,
            CatalogService catalogService,
            PointLedgerService pointLedgerService) {
        this.routeRepository = routeRepository;
        this.stopRepository = stopRepository;
        this.visitRepository = visitRepository;
        this.catalogService = catalogService;
        this.pointLedgerService = pointLedgerService;
    }

    @Transactional
    public RouteDto createRoute(Long touristId, CreateRouteRequest request) {
        List<Long> placeIds = request.placeIds();
        if (Set.copyOf(placeIds).size() != placeIds.size()) {
            throw ApiException.badRequest("DUPLICATE_STOPS", "Las paradas de la ruta deben ser distintas");
        }

        pointLedgerService.lockTourist(touristId);

        List<Place> accessiblePlaces = catalogService.getAccessiblePlacesByIds(placeIds);
        Map<Long, Place> placesById = accessiblePlaces.stream()
                .collect(Collectors.toMap(Place::getId, Function.identity()));
        if (placesById.size() != placeIds.size()) {
            throw ApiException.notFound("PLACE_NOT_FOUND", "Uno o más lugares no están disponibles");
        }

        Long communityId = placesById.get(placeIds.get(0)).getCommunityId();
        boolean sameCommunity = placeIds.stream()
                .allMatch(id -> communityId.equals(placesById.get(id).getCommunityId()));
        if (!sameCommunity) {
            throw ApiException.badRequest("DIFFERENT_COMMUNITIES",
                    "Todas las paradas de la ruta deben pertenecer a la misma comunidad");
        }

        TouristRoute route = new TouristRoute();
        route.setTouristId(touristId);
        route.setCommunityId(communityId);
        route.setName(request.name().trim());
        route.setTransportMode(request.transportMode());
        route.setStatus(RouteStatus.PENDING);
        TouristRoute savedRoute = routeRepository.save(route);

        List<RouteStop> stops = new ArrayList<>(placeIds.size());
        for (int i = 0; i < placeIds.size(); i++) {
            RouteStop stop = new RouteStop();
            stop.setRouteId(savedRoute.getId());
            stop.setCommunityId(communityId);
            stop.setPlaceId(placeIds.get(i));
            stop.setStopOrder(i + 1);
            stops.add(stop);
        }
        stopRepository.saveAll(stops);

        return RouteDto.from(savedRoute, List.copyOf(placeIds));
    }

    @Transactional(readOnly = true)
    public List<RouteDto> getRoutes(Long touristId) {
        List<TouristRoute> routes = routeRepository.findByTouristIdOrderByIdDesc(touristId);
        if (routes.isEmpty()) {
            return List.of();
        }
        List<Long> routeIds = routes.stream().map(TouristRoute::getId).toList();
        Map<Long, List<Long>> placeIdsByRoute = new HashMap<>();
        for (RouteStop stop : stopRepository.findByRouteIdInOrderByRouteIdAscStopOrderAsc(routeIds)) {
            placeIdsByRoute.computeIfAbsent(stop.getRouteId(), ignored -> new ArrayList<>())
                    .add(stop.getPlaceId());
        }
        return routes.stream()
                .map(route -> RouteDto.from(route, placeIdsByRoute.getOrDefault(route.getId(), List.of())))
                .toList();
    }

    @Transactional
    public RouteDto startRoute(Long touristId, Long routeId) {
        pointLedgerService.lockTourist(touristId);
        TouristRoute route = getOwnedRouteOrThrow(touristId, routeId);

        if (route.getStatus() == RouteStatus.COMPLETED) {
            throw ApiException.conflict("ROUTE_ALREADY_COMPLETED", "La ruta ya fue completada");
        }
        if (route.getStatus() == RouteStatus.PENDING) {
            route.setStatus(RouteStatus.IN_PROGRESS);
            route = routeRepository.save(route);
        }
        return RouteDto.from(route, getOrderedStopPlaceIds(routeId));
    }

    @Transactional
    public RouteCompletionDto completeRoute(Long touristId, Long routeId) {
        pointLedgerService.lockTourist(touristId);
        TouristRoute route = getOwnedRouteOrThrow(touristId, routeId);

        if (route.getStatus() == RouteStatus.PENDING) {
            throw ApiException.conflict("ROUTE_NOT_STARTED", "Debes iniciar la ruta antes de completarla");
        }

        List<Long> stopPlaceIds = getOrderedStopPlaceIds(routeId);
        if (route.getStatus() == RouteStatus.COMPLETED) {
            long availablePoints = pointLedgerService.getBalance(touristId).availablePoints();
            return new RouteCompletionDto(RouteDto.from(route, stopPlaceIds), 0, availablePoints);
        }

        Set<Long> uniqueStops = new HashSet<>(stopPlaceIds);
        long visitedCount = visitRepository.countByTouristIdAndPlaceIdIn(touristId, uniqueStops);
        if (visitedCount < uniqueStops.size()) {
            throw ApiException.conflict("ROUTE_STOPS_INCOMPLETE",
                    "Debes registrar la visita a todas las paradas antes de completar la ruta");
        }

        route.setStatus(RouteStatus.COMPLETED);
        route.setCompletedAt(Instant.now());
        route = routeRepository.save(route);

        int earnedPoints = 0;
        long scoringStops = catalogService.getAccessiblePlacesByIds(stopPlaceIds).stream()
                .filter(place -> place.getVisitPoints() != null && place.getVisitPoints() > 0)
                .count();
        if (scoringStops >= 2 && !pointLedgerService.hasRouteBonus(touristId)) {
            pointLedgerService.recordTransaction(
                    touristId,
                    PointTransactionKind.ROUTE_BONUS,
                    route.getId(),
                    ROUTE_BONUS_POINTS);
            earnedPoints = ROUTE_BONUS_POINTS;
        }

        long availablePoints = pointLedgerService.getBalance(touristId).availablePoints();
        return new RouteCompletionDto(RouteDto.from(route, stopPlaceIds), earnedPoints, availablePoints);
    }

    private TouristRoute getOwnedRouteOrThrow(Long touristId, Long routeId) {
        return routeRepository.findByIdAndTouristId(routeId, touristId)
                .orElseThrow(() -> ApiException.notFound("ROUTE_NOT_FOUND", "Ruta no encontrada"));
    }

    private List<Long> getOrderedStopPlaceIds(Long routeId) {
        return stopRepository.findByRouteIdOrderByStopOrderAsc(routeId).stream()
                .map(RouteStop::getPlaceId)
                .toList();
    }
}
