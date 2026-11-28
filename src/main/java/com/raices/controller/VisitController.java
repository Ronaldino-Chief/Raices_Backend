package com.raices.controller;

import com.raices.config.CurrentTouristId;
import com.raices.config.RequireTouristAuth;
import com.raices.dto.CreateVisitRequest;
import com.raices.dto.VisitResultDto;
import com.raices.service.VisitService;
import com.raices.service.VisitService.VisitOutcome;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/visits")
@RequireTouristAuth
public class VisitController {

    private final VisitService visitService;

    public VisitController(VisitService visitService) {
        this.visitService = visitService;
    }

    @PostMapping
    public ResponseEntity<VisitResultDto> registerVisit(
            @CurrentTouristId Long touristId,
            @Valid @RequestBody CreateVisitRequest request) {
        VisitOutcome outcome = visitService.registerVisit(touristId, request);
        HttpStatus status = outcome.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(outcome.result());
    }
}
