package com.raices.repository;

import com.raices.entity.Redemption;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RedemptionRepository extends JpaRepository<Redemption, Long> {

    Optional<Redemption> findByTouristIdAndRewardId(Long touristId, Long rewardId);

    boolean existsByCode(String code);
}
