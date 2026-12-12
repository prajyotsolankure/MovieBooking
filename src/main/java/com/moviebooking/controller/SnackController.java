package com.moviebooking.controller;

import com.moviebooking.dto.SnackDtos.SnackItemResponse;
import com.moviebooking.service.SnackService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/snacks")
@Tag(name = "Food & Beverages", description = "Theater concessions menu for checkout add-ons")
public class SnackController {

    private final SnackService snackService;

    public SnackController(SnackService snackService) {
        this.snackService = snackService;
    }

    @GetMapping
    @Operation(summary = "List available snacks, popcorn, and combos")
    public ResponseEntity<List<SnackItemResponse>> listSnacks() {
        return ResponseEntity.ok(snackService.getAvailableSnacks());
    }
}

