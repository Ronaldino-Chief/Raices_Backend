package com.raices.service;

import com.raices.config.RaicesProperties;
import com.raices.dto.CreateVisitRequest;
import com.raices.dto.VisitResultDto;
import com.raices.entity.Place;
import com.raices.entity.PointTransactionKind;
import com.raices.entity.VerificationMethod;
import com.raices.entity.Visit;
import com.raices.exception.ApiException;
import com.raices.repository.VisitRepository;
import com.raices.service.PointLedgerService.PointBalance;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VisitService {

    private final VisitRepository visitRepository;
    private final CatalogService catalogService;
    private final PointLedgerService pointLedgerService;
    private final RaicesProperties properties;

    public VisitService(
            VisitRepository visitRepository,
            CatalogService catalogService,
            PointLedgerService pointLedgerService,
            RaicesProperties properties) {
        this.visitRepository = visitRepository;
        this.catalogService = catalogService;
        this.pointLedgerService = pointLedgerService;
        this.properties = properties;
    }

    @Transactional
    public VisitOutcome registerVisit(Long touristId, CreateVisitRequest request) {
        if (request.verificationMethod() != VerificationMethod.DEMO || !properties.isDemoMode()) {
            throw ApiException.badRequest("VERIFICATION_NOT_AVAILABLE",
                    "Solo se permite verificación DEMO cuando DEMO_MODE está activo; GPS y QR no están implementados");
        }

        pointLedgerService.lockTourist(touristId);
        Place place = catalogService.getAccessiblePlaceOrThrow(request.placeId());

        Optional<Visit> existingOpt = visitRepository.findByTouristIdAndPlaceId(touristId, place.getId());
        if (existingOpt.isPresent()) {
            Visit existing = existingOpt.get();
            PointBalance balance = pointLedgerService.getBalance(touristId);
            return new VisitOutcome(
                    new VisitResultDto(
                            existing.getId(),
                            place.getId(),
                            0,
                            balance.totalEarnedPoints(),
                            balance.availablePoints(),
                            false,
                            true),
                    false);
        }

        int earnedPoints = place.getVisitPoints() == null ? 0 : place.getVisitPoints();
        Visit visit = new Visit();
        visit.setTouristId(touristId);
        visit.setPlaceId(place.getId());
        visit.setEarnedPoints(earnedPoints);
        visit.setVerificationMethod(VerificationMethod.DEMO);
        Visit saved = visitRepository.save(visit);

        if (earnedPoints > 0) {
            pointLedgerService.recordTransaction(
                    touristId,
                    PointTransactionKind.VISIT,
                    saved.getId(),
                    earnedPoints);
        }

        PointBalance balance = pointLedgerService.getBalance(touristId);
        return new VisitOutcome(
                new VisitResultDto(
                        saved.getId(),
                        place.getId(),
                        earnedPoints,
                        balance.totalEarnedPoints(),
                        balance.availablePoints(),
                        true,
                        false),
                true);
    }

    public record VisitOutcome(VisitResultDto result, boolean created) {
    }
}
