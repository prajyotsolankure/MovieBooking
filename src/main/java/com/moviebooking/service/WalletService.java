package com.moviebooking.service;

import com.moviebooking.dto.WalletDtos.WalletSummaryResponse;
import com.moviebooking.dto.WalletDtos.WalletTopUpRequest;
import com.moviebooking.dto.WalletDtos.WalletTransactionResponse;
import com.moviebooking.entity.User;
import com.moviebooking.entity.WalletTransaction;
import com.moviebooking.entity.enums.WalletTxType;
import com.moviebooking.exception.BusinessRuleException;
import com.moviebooking.exception.ResourceNotFoundException;
import com.moviebooking.repository.UserRepository;
import com.moviebooking.repository.WalletTransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Service
public class WalletService {

    private final UserRepository userRepository;
    private final WalletTransactionRepository walletTransactionRepository;

    public WalletService(UserRepository userRepository,
                         WalletTransactionRepository walletTransactionRepository) {
        this.userRepository = userRepository;
        this.walletTransactionRepository = walletTransactionRepository;
    }

    @Transactional(readOnly = true)
    public WalletSummaryResponse getWalletSummary(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        List<WalletTransactionResponse> txs = walletTransactionRepository
                .findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(tx -> new WalletTransactionResponse(
                        tx.getId(),
                        tx.getType(),
                        tx.getAmount(),
                        tx.getBalanceAfter(),
                        tx.getDescription(),
                        tx.getReferenceCode(),
                        tx.getCreatedAt()
                ))
                .toList();
        return new WalletSummaryResponse(user.getWalletBalance(), txs);
    }

    @Transactional
    public WalletSummaryResponse topUp(Long userId, WalletTopUpRequest request) {
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        BigDecimal amount = request.amount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal newBalance = user.getWalletBalance().add(amount);
        user.setWalletBalance(newBalance);
        userRepository.save(user);

        String ref = "WLT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        walletTransactionRepository.save(new WalletTransaction(
                user, WalletTxType.CREDIT, amount, newBalance, "Wallet top-up", ref));

        return getWalletSummary(userId);
    }

    @Transactional
    public void debitForBooking(Long userId, BigDecimal amount, String bookingReference) {
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (user.getWalletBalance().compareTo(amount) < 0) {
            throw new BusinessRuleException(
                    "Insufficient wallet balance (Available: ₹" + user.getWalletBalance() + ", Required: ₹" + amount + ")");
        }

        BigDecimal newBalance = user.getWalletBalance().subtract(amount);
        user.setWalletBalance(newBalance);
        userRepository.save(user);

        walletTransactionRepository.save(new WalletTransaction(
                user, WalletTxType.DEBIT, amount, newBalance,
                "Payment for booking " + bookingReference, bookingReference));
    }

    @Transactional
    public void creditRefund(Long userId, BigDecimal amount, String bookingReference) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        BigDecimal newBalance = user.getWalletBalance().add(amount);
        user.setWalletBalance(newBalance);
        userRepository.save(user);

        walletTransactionRepository.save(new WalletTransaction(
                user, WalletTxType.REFUND, amount, newBalance,
                "Refund for cancelled booking " + bookingReference, bookingReference));
    }
}

