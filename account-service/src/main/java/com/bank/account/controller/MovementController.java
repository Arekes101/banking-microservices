package com.bank.account.controller;

import com.bank.account.dto.MovementRequest;
import com.bank.account.service.MovementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Called only by transaction-service. The gateway has no route to /internal. */
@RestController
@RequestMapping("/internal/movements")
public class MovementController {

    private final MovementService movementService;

    public MovementController(MovementService movementService) {
        this.movementService = movementService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void move(@Valid @RequestBody MovementRequest request) {
        movementService.move(request);
    }
}
