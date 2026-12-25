package com.realestate.user.service;

import com.realestate.user.dto.UpdateProfileRequest;
import com.realestate.user.entity.UserProfile;
import com.realestate.user.exception.ApiException;
import com.realestate.user.repository.UserProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserProfileRepository userProfileRepository;
    private final RestClient restClient;

    @Value("${services.auth-url}")
    private String authServiceUrl;

    @Value("${internal.api-key}")
    private String internalApiKey;

    public UserService(UserProfileRepository userProfileRepository, RestClient restClient) {
        this.userProfileRepository = userProfileRepository;
        this.restClient = restClient;
    }

    public UserProfile getById(Long userId) {
        return userProfileRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User profile not found"));
    }

    public UserProfile getByEmail(String email) {
        return userProfileRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found with email: " + email));
    }

    public UserProfile updateMyProfile(Long userId, UpdateProfileRequest request) {
        UserProfile profile = getById(userId);
        profile.setFullName(request.getFullName().trim());
        profile.setPhone(request.getPhone().trim());
        profile.setCity(request.getCity() != null ? request.getCity().trim() : null);

        if ("AGENT".equals(profile.getRole())) {
            if (request.getAgencyName() == null || request.getAgencyName().isBlank()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Agency name is required for agents");
            }
            profile.setAgencyName(request.getAgencyName().trim());
        }

        profile.setUpdatedAt(LocalDateTime.now());
        UserProfile saved = userProfileRepository.save(profile);
        log.info("Updated user profile for userId={}, role={}", userId, profile.getRole());
        return saved;
    }

    public UserProfile createProfile(UserProfile payload) {
        if (payload.getId() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "User ID is required");
        }
        String normalizedEmail = payload.getEmail().trim().toLowerCase();
        if (userProfileRepository.existsByEmail(normalizedEmail)) {
            log.warn("Profile creation rejected: duplicate email for userId={}", payload.getId());
            throw new ApiException(HttpStatus.CONFLICT, "Profile already exists");
        }
        payload.setEmail(normalizedEmail);
        payload.setCreatedAt(LocalDateTime.now());
        payload.setUpdatedAt(LocalDateTime.now());
        UserProfile saved = userProfileRepository.save(payload);
        log.info("Created user profile: userId={}, role={}", saved.getId(), saved.getRole());
        return saved;
    }

    public List<UserProfile> getAllUsers() {
        return userProfileRepository.findAll();
    }

    @Transactional
    public UserProfile updateUserStatus(Long targetUserId, Long adminUserId, boolean enabled) {
        if (targetUserId.equals(adminUserId) && !enabled) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Admin cannot disable their own account");
        }

        UserProfile profile = getById(targetUserId);
        boolean previousEnabled = profile.isEnabled();
        if (previousEnabled == enabled) {
            return profile;
        }

        String syncUri = UriComponentsBuilder.fromUriString(authServiceUrl)
                .pathSegment("internal", "auth", "users", String.valueOf(targetUserId), "status")
                .toUriString();

        // Sync to AuthService first so user_db and auth_db never drift if AuthService is unreachable
        try {
            log.info("Admin userId={} changing enabled={} for targetUserId={}, syncing to AuthService",
                    adminUserId, enabled, targetUserId);
            restClient.put()
                    .uri(syncUri)
                    .header("X-Internal-Key", internalApiKey)
                    .body(Map.of("enabled", enabled))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            log.error("Failed to sync enabled={} to AuthService for targetUserId={}", enabled, targetUserId, ex);
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Failed to sync status with AuthService. No changes were applied.");
        }

        try {
            profile.setEnabled(enabled);
            profile.setUpdatedAt(LocalDateTime.now());
            UserProfile saved = userProfileRepository.save(profile);
            log.info("Updated enabled={} for targetUserId={} successfully", enabled, targetUserId);
            return saved;
        } catch (Exception ex) {
            log.error("Local DB save failed for targetUserId={}, compensating AuthService back to enabled={}",
                    targetUserId, previousEnabled, ex);
            // Compensate AuthService back to previous state if local DB save fails
            try {
                restClient.put()
                        .uri(syncUri)
                        .header("X-Internal-Key", internalApiKey)
                        .body(Map.of("enabled", previousEnabled))
                        .retrieve()
                        .toBodilessEntity();
            } catch (Exception compEx) {
                log.error("Compensation call to AuthService also failed for targetUserId={}", targetUserId, compEx);
            }
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not update user status");
        }
    }

    public Map<String, Long> getUserStatsByRole() {
        Map<String, Long> stats = new LinkedHashMap<>();
        stats.put("CUSTOMER", userProfileRepository.countByRole("CUSTOMER"));
        stats.put("AGENT", userProfileRepository.countByRole("AGENT"));
        stats.put("OWNER", userProfileRepository.countByRole("OWNER"));
        stats.put("ADMIN", userProfileRepository.countByRole("ADMIN"));
        stats.put("total", userProfileRepository.count());
        return stats;
    }
}
