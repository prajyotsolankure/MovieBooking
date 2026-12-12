package com.moviebooking.repository;

import com.moviebooking.entity.SnackItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SnackItemRepository extends JpaRepository<SnackItem, Long> {
    List<SnackItem> findByAvailableTrueOrderByCategoryAscPriceAsc();
}

