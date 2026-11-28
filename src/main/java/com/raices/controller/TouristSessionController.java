package com.raices.controller;

import com.raices.dto.TouristSessionDto;
import com.raices.service.TouristSessionService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tourists")
public class TouristSessionController {

    private final TouristSessionService sessionService;

    public TouristSessionController(TouristSessionService sessionService) {
        this.sessionService = sessionService;
    }

    @PostMapping("/session")
    @ResponseStatus(HttpStatus.CREATED)
    public TouristSessionDto createSession() {
        return sessionService.createSession();
    }
}
