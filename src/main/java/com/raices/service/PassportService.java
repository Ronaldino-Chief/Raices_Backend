package com.raices.service;

import com.raices.dto.PassportDto;
import com.raices.dto.PassportLevel;
import com.raices.entity.RouteStatus;
import com.raices.entity.Visit;
import com.raices.repository.TouristRouteRepository;
import com.raices.repository.VisitRepository;
import com.raices.service.PointLedgerService.PointBalance;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PassportService {

    private final PointLedgerService pointLedgerService;
    private final VisitRepository visitRepository;
    private final TouristRouteRepository routeRepository;

    public PassportService(
            PointLedgerService pointLedgerService,
            VisitRepository visitRepository,
            TouristRouteRepository routeRepository) {
        this.pointLedgerService = pointLedgerService;
        this.visitRepository = visitRepository;
        this.routeRepository = routeRepository;
    }

    @Transactional(readOnly = true)
    public PassportDto getPassport(Long touristId) {
        PointBalance balance = pointLedgerService.getBalance(touristId);
        List<Long> visitedPlaceIds = visitRepository.findByTouristIdOrderByIdAsc(touristId).stream()
                .map(Visit::getPlaceId)
                .toList();
        long completedRoutes = routeRepository.countByTouristIdAndStatus(touristId, RouteStatus.COMPLETED);
        PassportLevel level = PassportLevel.fromTotalEarnedPoints(balance.totalEarnedPoints());

        return new PassportDto(
                balance.totalEarnedPoints(),
                balance.availablePoints(),
                visitedPlaceIds,
                completedRoutes,
                level);
    }
}
