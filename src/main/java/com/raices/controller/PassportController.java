package com.raices.controller;

import com.raices.config.CurrentTouristId;
import com.raices.config.RequireTouristAuth;
import com.raices.dto.PassportDto;
import com.raices.service.PassportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/passport")
@RequireTouristAuth
public class PassportController {

    private final PassportService passportService;

    public PassportController(PassportService passportService) {
        this.passportService = passportService;
    }

    @GetMapping
    public PassportDto getPassport(@CurrentTouristId Long touristId) {
        return passportService.getPassport(touristId);
    }
}
