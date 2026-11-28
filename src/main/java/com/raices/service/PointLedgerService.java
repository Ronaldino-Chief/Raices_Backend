package com.raices.service;

import com.raices.entity.PointTransaction;
import com.raices.entity.PointTransactionKind;
import com.raices.entity.Tourist;
import com.raices.exception.ApiException;
import com.raices.repository.PointTransactionRepository;
import com.raices.repository.TouristPointBalanceProjection;
import com.raices.repository.TouristRepository;
import org.springframework.stereotype.Service;

/**
 * Shared ledger and pessimistic locking operations for tourist point balances.
 */
@Service
public class PointLedgerService {

    private final TouristRepository touristRepository;
    private final PointTransactionRepository pointTransactionRepository;

    public PointLedgerService(
            TouristRepository touristRepository,
            PointTransactionRepository pointTransactionRepository) {
        this.touristRepository = touristRepository;
        this.pointTransactionRepository = pointTransactionRepository;
    }

    public Tourist lockTourist(Long touristId) {
        return touristRepository.findByIdForUpdate(touristId)
                .orElseThrow(() -> ApiException.unauthorized("UNAUTHORIZED", "Token de sesión ausente o inválido"));
    }

    public PointBalance getBalance(Long touristId) {
        return pointTransactionRepository.findBalanceByTouristId(touristId)
                .map(PointBalance::from)
                .orElse(new PointBalance(0L, 0L));
    }

    public void recordTransaction(Long touristId, PointTransactionKind kind, Long sourceId, int delta) {
        PointTransaction tx = new PointTransaction();
        tx.setTouristId(touristId);
        tx.setKind(kind);
        tx.setSourceId(sourceId);
        tx.setDelta(delta);
        pointTransactionRepository.save(tx);
    }

    public boolean hasRouteBonus(Long touristId) {
        return pointTransactionRepository.existsByTouristIdAndKind(touristId, PointTransactionKind.ROUTE_BONUS);
    }

    public record PointBalance(long totalEarnedPoints, long availablePoints) {
        static PointBalance from(TouristPointBalanceProjection projection) {
            long earned = projection.getTotalEarnedPoints() == null ? 0L : projection.getTotalEarnedPoints();
            long available = projection.getAvailablePoints() == null ? 0L : projection.getAvailablePoints();
            return new PointBalance(earned, available);
        }
    }
}
