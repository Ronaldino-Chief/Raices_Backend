package com.raices.repository;

import com.raices.entity.PointTransaction;
import com.raices.entity.PointTransactionKind;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PointTransactionRepository extends JpaRepository<PointTransaction, Long> {

    boolean existsByTouristIdAndKind(Long touristId, PointTransactionKind kind);

    @Query(value = "SELECT total_earned_points AS totalEarnedPoints, available_points AS availablePoints "
            + "FROM tourist_point_balances WHERE tourist_id = :touristId", nativeQuery = true)
    Optional<TouristPointBalanceProjection> findBalanceByTouristId(@Param("touristId") Long touristId);
}
