package com.realestate.user.controller;

import com.realestate.user.dto.UpdateProfileRequest;
import com.realestate.user.entity.UserProfile;
import com.realestate.user.exception.ApiException;
import com.realestate.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users", description = "Profile management and admin user controls")
@SecurityRequirement(name = "bearerAuth")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    @Operation(summary = "Get current user profile")
    public ResponseEntity<UserProfile> getMyProfile(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(userService.getById(userId));
    }

    @PutMapping("/me")
    @Operation(summary = "Update current user profile")
    public ResponseEntity<UserProfile> updateMyProfile(Authentication auth,
                                                       @Valid @RequestBody UpdateProfileRequest request) {
        Long userId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(userService.updateMyProfile(userId, request));
    }

    @GetMapping("/admin/all")
    @Operation(summary = "Admin: list all users")
    public ResponseEntity<List<UserProfile>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @PutMapping("/admin/{id}/status")
    @Operation(summary = "Admin: enable or disable a user")
    public ResponseEntity<UserProfile> updateUserStatus(@PathVariable Long id,
                                                        @RequestBody Map<String, Boolean> body,
                                                        Authentication auth) {
        Boolean enabled = body.get("enabled");
        if (enabled == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Missing enabled field");
        }
        Long adminId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(userService.updateUserStatus(id, adminId, enabled));
    }

    @GetMapping("/admin/stats")
    @Operation(summary = "Admin: get user counts by role")
    public ResponseEntity<Map<String, Long>> getUserStats() {
        return ResponseEntity.ok(userService.getUserStatsByRole());
    }
}
