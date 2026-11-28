package com.raices.dto;

import com.raices.entity.Redemption;
import com.raices.entity.RedemptionStatus;

public record RedemptionDto(
        Long id,
        Long rewardId,
        String code,
        Integer spentPoints,
        long availablePoints,
        RedemptionStatus status,
        Boolean isDemo) {

    public static RedemptionDto from(Redemption redemption, long availablePoints, boolean isDemo) {
        return new RedemptionDto(
                redemption.getId(),
                redemption.getRewardId(),
                redemption.getCode(),
                redemption.getSpentPoints(),
                availablePoints,
                redemption.getStatus(),
                isDemo);
    }
}
