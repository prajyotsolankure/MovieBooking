package com.moviebooking.controller;

import com.moviebooking.dto.WalletDtos.*;
import com.moviebooking.security.UserPrincipal;
import com.moviebooking.service.NotificationService;
import com.moviebooking.service.WalletService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/wallet")
@Tag(name = "Wallet & Notifications", description = "CineBook wallet balance, top-ups, ledger, and booking notifications")
public class WalletController {

    private final WalletService walletService;
    private final NotificationService notificationService;

    public WalletController(WalletService walletService, NotificationService notificationService) {
        this.walletService = walletService;
        this.notificationService = notificationService;
    }

    @GetMapping
    @Operation(summary = "Get wallet balance and transaction history")
    public ResponseEntity<WalletSummaryResponse> getWallet(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(walletService.getWalletSummary(principal.getId()));
    }

    @PostMapping("/topup")
    @Operation(summary = "Add funds to wallet")
    public ResponseEntity<WalletSummaryResponse> topUp(
            @Valid @RequestBody WalletTopUpRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(walletService.topUp(principal.getId(), request));
    }

    @GetMapping("/notifications")
    @Operation(summary = "Get email and SMS notification logs for the user")
    public ResponseEntity<List<NotificationLogResponse>> notifications(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(notificationService.getUserNotifications(principal.getId()));
    }
}

