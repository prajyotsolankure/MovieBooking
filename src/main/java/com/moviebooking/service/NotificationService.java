package com.moviebooking.service;

import com.moviebooking.dto.WalletDtos.NotificationLogResponse;
import com.moviebooking.entity.NotificationLog;
import com.moviebooking.entity.User;
import com.moviebooking.entity.enums.NotificationChannel;
import com.moviebooking.repository.NotificationLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationLogRepository notificationLogRepository;

    public NotificationService(NotificationLogRepository notificationLogRepository) {
        this.notificationLogRepository = notificationLogRepository;
    }

    @Transactional
    public void dispatchBookingConfirmed(User user, String bookingRef, String title,
                                         String venueSummary, String seatSummary, BigDecimal totalAmount) {
        String subject = "M-Ticket Confirmed: " + title + " (" + bookingRef + ")";
        String message = "Hi " + user.getFullName() + ", your booking " + bookingRef
                + " for " + title + " at " + venueSummary
                + " (" + seatSummary + ") is confirmed. Total paid: ₹" + totalAmount + ".";

        notificationLogRepository.save(new NotificationLog(
                user, bookingRef, NotificationChannel.EMAIL, subject, message));
        notificationLogRepository.save(new NotificationLog(
                user, bookingRef, NotificationChannel.SMS,
                "Booking " + bookingRef + " Confirmed",
                "CineBook M-Ticket " + bookingRef + " for " + title + " (" + seatSummary + "). Show QR at entry."));
    }

    @Transactional
    public void dispatchBookingCancelled(User user, String bookingRef, String title, BigDecimal refundAmount) {
        String refundText = refundAmount != null && refundAmount.compareTo(BigDecimal.ZERO) > 0
                ? " Refund of ₹" + refundAmount + " initiated."
                : "";
        notificationLogRepository.save(new NotificationLog(
                user,
                bookingRef,
                NotificationChannel.EMAIL,
                "Booking Cancelled: " + bookingRef,
                "Hi " + user.getFullName() + ", your booking " + bookingRef + " for " + title
                        + " has been cancelled." + refundText));
    }

    @Transactional(readOnly = true)
    public List<NotificationLogResponse> getUserNotifications(Long userId) {
        return notificationLogRepository.findByUserIdOrderBySentAtDesc(userId).stream()
                .map(n -> new NotificationLogResponse(
                        n.getId(),
                        n.getBookingReference(),
                        n.getChannel(),
                        n.getSubject(),
                        n.getMessage(),
                        n.getSentAt()
                ))
                .toList();
    }
}

