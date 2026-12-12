package com.moviebooking.service;

import com.moviebooking.dto.MovieDtos.*;
import com.moviebooking.entity.Movie;
import com.moviebooking.exception.ResourceNotFoundException;
import com.moviebooking.repository.LiveEventRepository;
import com.moviebooking.repository.MovieRepository;
import com.moviebooking.repository.TheaterRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.TreeSet;

@Service
public class MovieService {

    private final MovieRepository movieRepository;
    private final TheaterRepository theaterRepository;
    private final LiveEventRepository liveEventRepository;

    public MovieService(MovieRepository movieRepository,
                        TheaterRepository theaterRepository,
                        LiveEventRepository liveEventRepository) {
        this.movieRepository = movieRepository;
        this.theaterRepository = theaterRepository;
        this.liveEventRepository = liveEventRepository;
    }

    @Transactional(readOnly = true)
    public PagedMovieResponse searchMovies(String search, String genre, String language,
                                           String format, Boolean comingSoon, int page, int size) {
        Pageable pageable = PageRequest.of(
                Math.max(0, page),
                Math.min(Math.max(1, size), 50),
                Sort.by(Sort.Direction.DESC, "releaseDate", "rating")
        );
        Page<MovieResponse> result = movieRepository.searchActiveMovies(
                normalizeBlank(search),
                normalizeBlank(genre),
                normalizeBlank(language),
                normalizeBlank(format),
                comingSoon,
                pageable
        ).map(this::toResponse);

        return new PagedMovieResponse(
                result.getContent(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    @Transactional(readOnly = true)
    public MovieResponse getMovie(Long id) {
        Movie movie = movieRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found with id: " + id));
        return toResponse(movie);
    }

    @Transactional(readOnly = true)
    public MovieFiltersResponse getFilterOptions() {
        TreeSet<String> cities = new TreeSet<>(theaterRepository.findDistinctCities());
        cities.addAll(liveEventRepository.findDistinctCities());
        return new MovieFiltersResponse(
                movieRepository.findDistinctActiveGenres(),
                movieRepository.findDistinctActiveLanguages(),
                cities.stream().toList()
        );
    }

    @Transactional
    public MovieResponse createMovie(MovieRequest request) {
        Movie movie = new Movie(
                request.title().trim(),
                request.description().trim(),
                request.genre().trim(),
                request.language().trim(),
                request.durationMinutes(),
                request.releaseDate(),
                request.rating(),
                request.certification().trim(),
                normalizeBlank(request.posterUrl()),
                request.active() == null || request.active()
        );
        applyExtendedFields(movie, request);
        return toResponse(movieRepository.save(movie));
    }

    @Transactional
    public MovieResponse updateMovie(Long id, MovieRequest request) {
        Movie movie = movieRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found with id: " + id));
        movie.setTitle(request.title().trim());
        movie.setDescription(request.description().trim());
        movie.setGenre(request.genre().trim());
        movie.setLanguage(request.language().trim());
        movie.setDurationMinutes(request.durationMinutes());
        movie.setReleaseDate(request.releaseDate());
        movie.setRating(request.rating());
        movie.setCertification(request.certification().trim());
        movie.setPosterUrl(normalizeBlank(request.posterUrl()));
        if (request.active() != null) {
            movie.setActive(request.active());
        }
        applyExtendedFields(movie, request);
        return toResponse(movieRepository.save(movie));
    }

    @Transactional
    public void deactivateMovie(Long id) {
        Movie movie = movieRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found with id: " + id));
        movie.setActive(false);
        movieRepository.save(movie);
    }

    private void applyExtendedFields(Movie movie, MovieRequest request) {
        movie.setFormats(normalizeBlank(request.formats()) != null ? request.formats().trim() : "2D");
        movie.setCastMembers(normalizeBlank(request.castMembers()));
        movie.setDirector(normalizeBlank(request.director()));
        movie.setTrailerUrl(normalizeBlank(request.trailerUrl()));
        movie.setComingSoon(Boolean.TRUE.equals(request.comingSoon()));
    }

    public MovieResponse toResponse(Movie movie) {
        return new MovieResponse(
                movie.getId(),
                movie.getTitle(),
                movie.getDescription(),
                movie.getGenre(),
                movie.getLanguage(),
                movie.getDurationMinutes(),
                movie.getReleaseDate(),
                movie.getRating(),
                movie.getCertification(),
                movie.getPosterUrl(),
                movie.getFormats(),
                movie.getCastMembers(),
                movie.getDirector(),
                movie.getTrailerUrl(),
                movie.isComingSoon(),
                movie.getReviewCount(),
                movie.isActive()
        );
    }

    private String normalizeBlank(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
