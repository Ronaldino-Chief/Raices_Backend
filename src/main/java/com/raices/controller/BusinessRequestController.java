package com.raices.controller;

import com.raices.config.CurrentTouristId;
import com.raices.config.RequireTouristAuth;
import com.raices.dto.BusinessRequestResultDto;
import com.raices.dto.CreateBusinessRequest;
import com.raices.service.BusinessRequestService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/business-requests")
@RequireTouristAuth
public class BusinessRequestController {

    private final BusinessRequestService businessRequestService;

    public BusinessRequestController(BusinessRequestService businessRequestService) {
        this.businessRequestService = businessRequestService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BusinessRequestResultDto createBusinessRequest(
            @CurrentTouristId Long touristId,
            @Valid @RequestBody CreateBusinessRequest request) {
        return businessRequestService.createBusinessRequest(request);
    }
}
