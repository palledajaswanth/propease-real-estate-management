package com.realestate.auth.service;

import com.realestate.auth.config.JwtUtil;
import com.realestate.auth.dto.AuthResponse;
import com.realestate.auth.dto.LoginRequest;
import com.realestate.auth.dto.RegisterRequest;
import com.realestate.auth.dto.UserProfilePayload;
import com.realestate.auth.entity.AuthUser;
import com.realestate.auth.entity.Role;
import com.realestate.auth.exception.ApiException;
import com.realestate.auth.repository.AuthUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final AuthUserRepository authUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final RestClient restClient;

    @Value("${services.user-url}")
    private String userServiceUrl;

    @Value("${internal.api-key}")
    private String internalApiKey;

    public AuthService(AuthUserRepository authUserRepository,
                       PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil,
                       RestClient restClient) {
        this.authUserRepository = authUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.restClient = restClient;
    }

    public AuthResponse register(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        String masked = maskEmail(email);
        log.info("Registration attempt for email={}, role={}", masked, request.getRole());

        if (authUserRepository.existsByEmail(email)) {
            log.warn("Registration rejected: duplicate email={}", masked);
            throw new ApiException(HttpStatus.BAD_REQUEST, "Email is already registered");
        }

        Role role;
        try {
            role = Role.valueOf(request.getRole().trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            log.warn("Registration rejected: invalid role={}", request.getRole());
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid role. Choose CUSTOMER, AGENT, or OWNER");
        }

        if (role == Role.ADMIN) {
            log.warn("Blocked unauthorized attempt to register ADMIN account");
            throw new ApiException(HttpStatus.BAD_REQUEST, "Admin account cannot be registered from the UI");
        }

        if (role == Role.AGENT && (request.getAgencyName() == null || request.getAgencyName().isBlank())) {
            log.warn("Agent registration rejected: missing agencyName");
            throw new ApiException(HttpStatus.BAD_REQUEST, "Agency name is required for agents");
        }

        AuthUser user = new AuthUser();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole(role);
        user.setEnabled(true);
        user = authUserRepository.save(user);

        UserProfilePayload profilePayload = new UserProfilePayload();
        profilePayload.setId(user.getId());
        profilePayload.setEmail(email);
        profilePayload.setFullName(request.getFullName().trim());
        profilePayload.setPhone(request.getPhone().trim());
        profilePayload.setRole(role.name());
        profilePayload.setAgencyName(request.getAgencyName());
        profilePayload.setCity(request.getCity());
        profilePayload.setEnabled(true);

        try {
            String usersUri = UriComponentsBuilder.fromUriString(userServiceUrl)
                    .path("/internal/users")
                    .toUriString();
            log.debug("Calling UserService POST /internal/users for userId={}", user.getId());
            restClient.post()
                    .uri(usersUri)
                    .header("X-Internal-Key", internalApiKey)
                    .body(profilePayload)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            log.error("UserService profile creation failed for userId={}, rolling back AuthUser", user.getId(), ex);
            authUserRepository.deleteById(user.getId());
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Could not create user profile in UserService. Make sure UserService is running.");
        }

        String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole().name());
        log.info("User registered successfully: userId={}, role={}", user.getId(), user.getRole());
        return new AuthResponse(token, user.getId(), user.getEmail(), profilePayload.getFullName(), user.getRole().name());
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        String masked = maskEmail(email);
        log.debug("Login attempt for email={}", masked);

        AuthUser user = authUserRepository.findByEmail(email)
                .orElseThrow(() -> {
                    log.warn("Failed login: unknown email={}", masked);
                    return new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
                });

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            log.warn("Failed login: invalid password for userId={}", user.getId());
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        if (!user.isEnabled()) {
            log.warn("Blocked login for disabled account: userId={}", user.getId());
            throw new ApiException(HttpStatus.FORBIDDEN, "Your account is disabled. Please contact admin.");
        }

        String fullName = user.getEmail();
        try {
            String userByIdUri = UriComponentsBuilder.fromUriString(userServiceUrl)
                    .pathSegment("internal", "users", String.valueOf(user.getId()))
                    .toUriString();
            log.debug("Fetching profile from UserService for userId={}", user.getId());
            UserProfilePayload profile = restClient.get()
                    .uri(userByIdUri)
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .body(UserProfilePayload.class);
            if (profile != null && profile.getFullName() != null) {
                fullName = profile.getFullName();
            }
        } catch (Exception ex) {
            log.warn("Could not fetch profile from UserService for userId={}, using email fallback", user.getId());
        }

        String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole().name());
        log.info("Login successful: userId={}, role={}", user.getId(), user.getRole());
        return new AuthResponse(token, user.getId(), user.getEmail(), fullName, user.getRole().name());
    }

    public void updateUserStatus(Long userId, boolean enabled) {
        AuthUser user = authUserRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        user.setEnabled(enabled);
        authUserRepository.save(user);
        log.info("Updated auth enabled={} for userId={}", enabled, userId);
    }

    private String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 1) {
            return "***";
        }
        return email.charAt(0) + "***" + email.substring(at);
    }
}
