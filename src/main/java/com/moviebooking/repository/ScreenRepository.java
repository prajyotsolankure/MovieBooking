package com.moviebooking.repository;

import com.moviebooking.entity.Screen;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ScreenRepository extends JpaRepository<Screen, Long> {
    @Query("SELECT s FROM Screen s JOIN FETCH s.theater WHERE s.theater.id = :theaterId ORDER BY s.name")
    List<Screen> findByTheaterIdWithTheater(@Param("theaterId") Long theaterId);

    @Query("SELECT s FROM Screen s JOIN FETCH s.theater ORDER BY s.theater.city, s.theater.name, s.name")
    List<Screen> findAllWithTheater();
}

