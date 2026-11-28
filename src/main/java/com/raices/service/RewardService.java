package com.raices.service;

import com.raices.config.RaicesProperties;
import com.raices.dto.RedemptionDto;
import com.raices.dto.RewardDto;
import com.raices.entity.PointTransactionKind;
import com.raices.entity.Redemption;
import com.raices.entity.RedemptionStatus;
import com.raices.entity.Reward;
import com.raices.exception.ApiException;
import com.raices.repository.RedemptionRepository;
import com.raices.repository.RewardRepository;
import java.security.SecureRandom;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RewardService {

    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 8;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final RewardRepository rewardRepository;
    private final RedemptionRepository redemptionRepository;
    private final PointLedgerService pointLedgerService;
    private final RaicesProperties properties;

    public RewardService(
            RewardRepository rewardRepository,
            RedemptionRepository redemptionRepository,
            PointLedgerService pointLedgerService,
            RaicesProperties properties) {
        this.rewardRepository = rewardRepository;
        this.redemptionRepository = redemptionRepository;
        this.pointLedgerService = pointLedgerService;
        this.properties = properties;
    }

    @Transactional(readOnly = true)
    public List<RewardDto> getActiveRewards() {
        // Real rewards remain disabled in this MVP until partner verification and agreements exist.
        if (!properties.isDemoMode()) {
            return List.of();
        }
        return rewardRepository.findByActiveTrueOrderByIdAsc().stream()
                .filter(reward -> Boolean.TRUE.equals(reward.getIsDemo()))
                .map(RewardDto::from)
                .toList();
    }

    @Transactional
    public RedemptionOutcome redeemReward(Long touristId, Long rewardId) {
        pointLedgerService.lockTourist(touristId);
        Reward reward = rewardRepository.findByIdForUpdate(rewardId)
                .orElseThrow(() -> ApiException.notFound("REWARD_NOT_FOUND", "Recompensa no disponible"));

        if (!Boolean.TRUE.equals(reward.getActive())
                || !properties.isDemoMode()
                || !Boolean.TRUE.equals(reward.getIsDemo())) {
            throw ApiException.notFound("REWARD_NOT_FOUND", "Recompensa no disponible");
        }

        Optional<Redemption> existingOpt = redemptionRepository.findByTouristIdAndRewardId(touristId, rewardId);
        if (existingOpt.isPresent()) {
            long availablePoints = pointLedgerService.getBalance(touristId).availablePoints();
            return new RedemptionOutcome(
                    RedemptionDto.from(existingOpt.get(), availablePoints, Boolean.TRUE.equals(reward.getIsDemo())),
                    false);
        }

        if (reward.getStock() <= 0) {
            throw ApiException.conflict("OUT_OF_STOCK", "Recompensa sin stock disponible");
        }

        long availablePoints = pointLedgerService.getBalance(touristId).availablePoints();
        int cost = reward.getRequiredPoints();
        if (availablePoints < cost) {
            throw ApiException.conflict("INSUFFICIENT_POINTS", "Puntos insuficientes");
        }

        reward.setStock(reward.getStock() - 1);
        rewardRepository.save(reward);

        Redemption redemption = new Redemption();
        redemption.setTouristId(touristId);
        redemption.setRewardId(rewardId);
        redemption.setSpentPoints(cost);
        redemption.setCode(generateUniqueCode());
        redemption.setStatus(RedemptionStatus.ISSUED);
        Redemption saved = redemptionRepository.save(redemption);

        pointLedgerService.recordTransaction(
                touristId,
                PointTransactionKind.REDEMPTION,
                saved.getId(),
                -cost);

        long updatedAvailablePoints = pointLedgerService.getBalance(touristId).availablePoints();
        return new RedemptionOutcome(
                RedemptionDto.from(saved, updatedAvailablePoints, Boolean.TRUE.equals(reward.getIsDemo())),
                true);
    }

    private String generateUniqueCode() {
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder sb = new StringBuilder("RAI-");
            for (int i = 0; i < CODE_LENGTH; i++) {
                sb.append(CODE_ALPHABET.charAt(SECURE_RANDOM.nextInt(CODE_ALPHABET.length())));
            }
            String candidate = sb.toString();
            if (!redemptionRepository.existsByCode(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("No se pudo generar un código de canje único");
    }

    public record RedemptionOutcome(RedemptionDto result, boolean created) {
    }
}
