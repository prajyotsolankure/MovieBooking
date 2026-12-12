package com.moviebooking.controller;

import com.moviebooking.dto.TheaterDtos.*;
import com.moviebooking.service.TheaterService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/theaters")
@Tag(name = "Theaters", description = "Public theater and screen listing")
public class TheaterController {

    private final TheaterService theaterService;

    public TheaterController(TheaterService theaterService) {
        this.theaterService = theaterService;
    }

    @GetMapping
    @Operation(summary = "List theaters optionally filtered by city")
    public ResponseEntity<List<TheaterResponse>> listTheaters(
            @RequestParam(required = false) String city) {
        return ResponseEntity.ok(theaterService.getTheaters(city));
    }

    @GetMapping("/screens")
    @Operation(summary = "List all screens across theaters")
    public ResponseEntity<List<ScreenResponse>> listScreens() {
        return ResponseEntity.ok(theaterService.getAllScreens());
    }
}

