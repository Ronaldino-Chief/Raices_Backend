package com.raices.controller;

import com.raices.config.CurrentTouristId;
import com.raices.config.RequireTouristAuth;
import com.raices.dto.RedemptionDto;
import com.raices.dto.RewardDto;
import com.raices.service.RewardService;
import com.raices.service.RewardService.RedemptionOutcome;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/rewards")
@RequireTouristAuth
public class RewardController {

    private final RewardService rewardService;

    public RewardController(RewardService rewardService) {
        this.rewardService = rewardService;
    }

    @GetMapping
    public List<RewardDto> getRewards() {
        return rewardService.getActiveRewards();
    }

    @PostMapping("/{id}/redeem")
    public ResponseEntity<RedemptionDto> redeemReward(
            @CurrentTouristId Long touristId,
            @PathVariable Long id) {
        RedemptionOutcome outcome = rewardService.redeemReward(touristId, id);
        HttpStatus status = outcome.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(outcome.result());
    }
}
