package com.moviebooking.service;

import com.moviebooking.dto.AuthDtos.*;
import com.moviebooking.entity.User;
import com.moviebooking.entity.enums.Role;
import com.moviebooking.exception.DuplicateResourceException;
import com.moviebooking.repository.UserRepository;
import com.moviebooking.security.JwtService;
import com.moviebooking.security.UserPrincipal;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email already exists");
        }

        User user = new User(
                request.fullName().trim(),
                normalizedEmail,
                passwordEncoder.encode(request.password()),
                request.phone() != null ? request.phone().trim() : null,
                Role.USER
        );
        User saved = userRepository.save(user);
        UserPrincipal principal = new UserPrincipal(saved);
        return buildAuthResponse(principal);
    }

    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.email().trim().toLowerCase(),
                        request.password()
                )
        );
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        return buildAuthResponse(principal);
    }

    public UserSummary toSummary(UserPrincipal principal) {
        User user = userRepository.findById(principal.getId()).orElse(null);
        return new UserSummary(
                principal.getId(),
                principal.getFullName(),
                principal.getEmail(),
                principal.getPhone(),
                principal.getRole(),
                user != null ? user.getWalletBalance() : java.math.BigDecimal.ZERO
        );
    }

    private AuthResponse buildAuthResponse(UserPrincipal principal) {
        String token = jwtService.generateToken(principal);
        return new AuthResponse(
                token,
                "Bearer",
                jwtService.getExpirationMs(),
                toSummary(principal)
        );
    }
}

