package com.moviebooking.repository;

import com.moviebooking.entity.Theater;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TheaterRepository extends JpaRepository<Theater, Long> {
    List<Theater> findByCityIgnoreCaseOrderByNameAsc(String city);

    @Query("SELECT DISTINCT t.city FROM Theater t ORDER BY t.city")
    List<String> findDistinctCities();
}

