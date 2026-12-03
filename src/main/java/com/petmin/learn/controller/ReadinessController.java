package com.petmin.learn.controller;

import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ReadinessController {
    private final ApplicationAvailability application;

    ReadinessController(ApplicationAvailability application) {
        this.application = application;
    }

    @GetMapping("/healthz")
    ResponseEntity<Void> readiness() {
        return application.getReadinessState() == ReadinessState.ACCEPTING_TRAFFIC
                ? ResponseEntity.noContent().build()
                : ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
    }
}
