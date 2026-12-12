package com.moviebooking.service;

import com.moviebooking.dto.OfferDtos.*;
import com.moviebooking.entity.PromoCode;
import com.moviebooking.entity.enums.DiscountType;
import com.moviebooking.exception.BusinessRuleException;
import com.moviebooking.exception.DuplicateResourceException;
import com.moviebooking.repository.PromoCodeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class PromoOfferService {

    private final PromoCodeRepository promoCodeRepository;

    public PromoOfferService(PromoCodeRepository promoCodeRepository) {
        this.promoCodeRepository = promoCodeRepository;
    }

    @Transactional(readOnly = true)
    public List<PromoCodeResponse> getActiveOffers() {
        return promoCodeRepository.findActiveOffers(LocalDateTime.now()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PromoCodeResponse> getAllOffersForAdmin() {
        return promoCodeRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public PromoCodeResponse createPromoCode(CreatePromoCodeRequest request) {
        String normalizedCode = request.code().trim().toUpperCase();
        if (promoCodeRepository.findByCodeIgnoreCase(normalizedCode).isPresent()) {
            throw new DuplicateResourceException("Promo code already exists: " + normalizedCode);
        }
        if (!request.validUntil().isAfter(request.validFrom())) {
            throw new BusinessRuleException("validUntil must be after validFrom");
        }

        PromoCode promo = new PromoCode(
                normalizedCode,
                request.title().trim(),
                request.description() != null ? request.description().trim() : null,
                request.discountType(),
                request.discountValue(),
                request.maxDiscountAmount(),
                request.minOrderAmount(),
                request.validFrom(),
                request.validUntil(),
                request.usageLimit(),
                true
        );
        return toResponse(promoCodeRepository.save(promo));
    }

    @Transactional(readOnly = true)
    public ValidatePromoResponse validatePromo(ValidatePromoRequest request) {
        String code = request.code().trim().toUpperCase();
        PromoCode promo = promoCodeRepository.findByCodeIgnoreCase(code).orElse(null);
        if (promo == null) {
            return new ValidatePromoResponse(false, code, "Invalid promo code", BigDecimal.ZERO);
        }
        try {
            BigDecimal discount = computeDiscount(promo, request.orderSubtotal());
            return new ValidatePromoResponse(true, promo.getCode(),
                    promo.getTitle() + " applied (Saved ₹" + discount + ")", discount);
        } catch (BusinessRuleException ex) {
            return new ValidatePromoResponse(false, promo.getCode(), ex.getMessage(), BigDecimal.ZERO);
        }
    }

    @Transactional
    public BigDecimal applyAndConsumePromo(String code, BigDecimal orderSubtotal) {
        PromoCode promo = promoCodeRepository.findByCodeIgnoreCaseForUpdate(code.trim())
                .orElseThrow(() -> new BusinessRuleException("Invalid promo code: " + code));

        BigDecimal discount = computeDiscount(promo, orderSubtotal);
        promo.setUsedCount(promo.getUsedCount() + 1);
        promoCodeRepository.save(promo);
        return discount;
    }

    private BigDecimal computeDiscount(PromoCode promo, BigDecimal orderSubtotal) {
        LocalDateTime now = LocalDateTime.now();
        if (!promo.isActive()) {
            throw new BusinessRuleException("This promo code is currently inactive");
        }
        if (now.isBefore(promo.getValidFrom()) || now.isAfter(promo.getValidUntil())) {
            throw new BusinessRuleException("This promo code has expired or is not active yet");
        }
        if (promo.getUsedCount() >= promo.getUsageLimit()) {
            throw new BusinessRuleException("This promo code has reached its usage limit");
        }
        if (orderSubtotal.compareTo(promo.getMinOrderAmount()) < 0) {
            throw new BusinessRuleException("Minimum order amount of ₹" + promo.getMinOrderAmount() + " required");
        }

        BigDecimal discount;
        if (promo.getDiscountType() == DiscountType.PERCENTAGE) {
            discount = orderSubtotal.multiply(promo.getDiscountValue())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            if (promo.getMaxDiscountAmount() != null && discount.compareTo(promo.getMaxDiscountAmount()) > 0) {
                discount = promo.getMaxDiscountAmount();
            }
        } else {
            discount = promo.getDiscountValue();
        }

        if (discount.compareTo(orderSubtotal) > 0) {
            discount = orderSubtotal;
        }
        return discount.setScale(2, RoundingMode.HALF_UP);
    }

    private PromoCodeResponse toResponse(PromoCode p) {
        return new PromoCodeResponse(
                p.getId(),
                p.getCode(),
                p.getTitle(),
                p.getDescription(),
                p.getDiscountType(),
                p.getDiscountValue(),
                p.getMaxDiscountAmount(),
                p.getMinOrderAmount(),
                p.getValidFrom(),
                p.getValidUntil(),
                p.getUsageLimit(),
                p.getUsedCount(),
                p.isActive()
        );
    }
}

