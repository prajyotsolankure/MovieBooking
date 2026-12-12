package com.moviebooking.controller;

import com.moviebooking.dto.OfferDtos.*;
import com.moviebooking.service.PromoOfferService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/offers")
@Tag(name = "Offers & Promos", description = "Active discount coupons and promo code validation")
public class OfferController {

    private final PromoOfferService promoOfferService;

    public OfferController(PromoOfferService promoOfferService) {
        this.promoOfferService = promoOfferService;
    }

    @GetMapping
    @Operation(summary = "List active promo codes and offers")
    public ResponseEntity<List<PromoCodeResponse>> listActiveOffers() {
        return ResponseEntity.ok(promoOfferService.getActiveOffers());
    }

    @PostMapping("/validate")
    @Operation(summary = "Validate a promo code against an order subtotal")
    public ResponseEntity<ValidatePromoResponse> validatePromo(@Valid @RequestBody ValidatePromoRequest request) {
        return ResponseEntity.ok(promoOfferService.validatePromo(request));
    }
}

