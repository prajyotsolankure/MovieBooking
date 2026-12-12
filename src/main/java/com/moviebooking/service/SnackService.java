package com.moviebooking.service;

import com.moviebooking.dto.SnackDtos.*;
import com.moviebooking.entity.SnackItem;
import com.moviebooking.repository.SnackItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SnackService {

    private final SnackItemRepository snackItemRepository;

    public SnackService(SnackItemRepository snackItemRepository) {
        this.snackItemRepository = snackItemRepository;
    }

    @Transactional(readOnly = true)
    public List<SnackItemResponse> getAvailableSnacks() {
        return snackItemRepository.findByAvailableTrueOrderByCategoryAscPriceAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public SnackItemResponse createSnack(CreateSnackRequest request) {
        SnackItem item = new SnackItem(
                request.name().trim(),
                request.description() != null ? request.description().trim() : null,
                request.category(),
                request.price(),
                request.vegetarian(),
                true
        );
        return toResponse(snackItemRepository.save(item));
    }

    private SnackItemResponse toResponse(SnackItem s) {
        return new SnackItemResponse(
                s.getId(),
                s.getName(),
                s.getDescription(),
                s.getCategory(),
                s.getPrice(),
                s.isVegetarian(),
                s.isAvailable()
        );
    }
}

