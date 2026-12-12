package com.moviebooking.service;

import com.moviebooking.dto.MovieDtos.MovieResponse;
import com.moviebooking.dto.ReviewDtos.*;
import com.moviebooking.entity.Movie;
import com.moviebooking.entity.MovieReview;
import com.moviebooking.entity.User;
import com.moviebooking.entity.WatchlistItem;
import com.moviebooking.exception.ResourceNotFoundException;
import com.moviebooking.repository.MovieRepository;
import com.moviebooking.repository.MovieReviewRepository;
import com.moviebooking.repository.UserRepository;
import com.moviebooking.repository.WatchlistItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class ReviewAndWatchlistService {

    private final MovieReviewRepository reviewRepository;
    private final WatchlistItemRepository watchlistRepository;
    private final MovieRepository movieRepository;
    private final UserRepository userRepository;
    private final MovieService movieService;

    public ReviewAndWatchlistService(MovieReviewRepository reviewRepository,
                                     WatchlistItemRepository watchlistRepository,
                                     MovieRepository movieRepository,
                                     UserRepository userRepository,
                                     MovieService movieService) {
        this.reviewRepository = reviewRepository;
        this.watchlistRepository = watchlistRepository;
        this.movieRepository = movieRepository;
        this.userRepository = userRepository;
        this.movieService = movieService;
    }

    @Transactional(readOnly = true)
    public List<MovieReviewResponse> getMovieReviews(Long movieId) {
        if (!movieRepository.existsById(movieId)) {
            throw new ResourceNotFoundException("Movie not found with id: " + movieId);
        }
        return reviewRepository.findByMovieIdWithUser(movieId).stream()
                .map(r -> new MovieReviewResponse(
                        r.getId(),
                        movieId,
                        r.getUser().getFullName(),
                        r.getRating(),
                        r.getComment(),
                        r.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
    public MovieReviewResponse addOrUpdateReview(Long movieId, Long userId, CreateReviewRequest request) {
        Movie movie = movieRepository.findById(movieId)
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found with id: " + movieId));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        MovieReview review = reviewRepository.findByMovieIdAndUserId(movieId, userId)
                .orElseGet(() -> new MovieReview(movie, user, request.rating(), null));
        review.setRating(request.rating());
        review.setComment(request.comment() != null ? request.comment().trim() : null);

        MovieReview saved = reviewRepository.save(review);

        List<MovieReview> allReviews = reviewRepository.findByMovieIdWithUser(movieId);
        if (!allReviews.isEmpty()) {
            double avg = allReviews.stream().mapToInt(MovieReview::getRating).average().orElse(0.0);
            movie.setRating(BigDecimal.valueOf(avg).setScale(1, RoundingMode.HALF_UP));
            movie.setReviewCount(allReviews.size());
            movieRepository.save(movie);
        }

        return new MovieReviewResponse(
                saved.getId(),
                movieId,
                user.getFullName(),
                saved.getRating(),
                saved.getComment(),
                saved.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<MovieResponse> getWatchlist(Long userId) {
        return watchlistRepository.findByUserIdWithMovie(userId).stream()
                .map(w -> movieService.toResponse(w.getMovie()))
                .toList();
    }

    @Transactional
    public void addToWatchlist(Long userId, Long movieId) {
        if (watchlistRepository.existsByUserIdAndMovieId(userId, movieId)) {
            return;
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Movie movie = movieRepository.findById(movieId)
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found with id: " + movieId));
        watchlistRepository.save(new WatchlistItem(user, movie));
    }

    @Transactional
    public void removeFromWatchlist(Long userId, Long movieId) {
        watchlistRepository.deleteByUserIdAndMovieId(userId, movieId);
    }
}

