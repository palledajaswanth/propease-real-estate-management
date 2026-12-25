package com.realestate.property.controller;

import com.realestate.property.dto.PropertyRequest;
import com.realestate.property.entity.Property;
import com.realestate.property.entity.PropertyImage;
import com.realestate.property.service.PropertyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/properties")
@Tag(name = "Properties", description = "Property listings, images, and admin moderation")
public class PropertyController {

    private final PropertyService propertyService;

    public PropertyController(PropertyService propertyService) {
        this.propertyService = propertyService;
    }

    @GetMapping("/featured")
    @Operation(summary = "Get featured available properties (public)")
    public ResponseEntity<List<Property>> getFeatured() {
        return ResponseEntity.ok(propertyService.getFeaturedProperties());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get property details by ID (public)")
    public ResponseEntity<Property> getById(@PathVariable Long id) {
        return ResponseEntity.ok(propertyService.getById(id));
    }

    @GetMapping("/{id}/similar")
    @Operation(summary = "Get similar properties in same locality (public)")
    public ResponseEntity<List<Property>> getSimilar(@PathVariable Long id) {
        return ResponseEntity.ok(propertyService.getSimilarProperties(id));
    }

    @GetMapping("/my")
    @Operation(summary = "Get listings owned by logged-in agent/owner", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<List<Property>> getMyProperties(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(propertyService.getMyProperties(userId));
    }

    @PostMapping
    @Operation(summary = "Create a property listing (AGENT/OWNER)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Property> create(Authentication auth,
                                           @Valid @RequestBody PropertyRequest request) {
        Long userId = (Long) auth.getPrincipal();
        String role = auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
        return ResponseEntity.status(HttpStatus.CREATED).body(propertyService.createProperty(userId, role, request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update own property listing (AGENT/OWNER)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Property> update(@PathVariable Long id,
                                           Authentication auth,
                                           @Valid @RequestBody PropertyRequest request) {
        Long userId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(propertyService.updateProperty(id, userId, request));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update property status (AGENT/OWNER)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Property> updateStatus(@PathVariable Long id,
                                                 Authentication auth,
                                                 @RequestBody Map<String, String> body) {
        Long userId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(propertyService.updateStatus(id, userId, body.get("status")));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete property listing (owner or ADMIN)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        String role = auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
        propertyService.deleteProperty(id, userId, role);
        return ResponseEntity.ok(Map.of("message", "Property deleted"));
    }

    @PostMapping("/{id}/images")
    @Operation(summary = "Upload up to 5 JPG/PNG property images (max 2 MB each)", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<List<PropertyImage>> uploadImages(@PathVariable Long id,
                                                            Authentication auth,
                                                            @RequestParam("files") MultipartFile[] files) {
        Long userId = (Long) auth.getPrincipal();
        return ResponseEntity.status(HttpStatus.CREATED).body(propertyService.uploadImages(id, userId, files));
    }

    @DeleteMapping("/{id}/images/{imageId}")
    @Operation(summary = "Delete a property image", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Map<String, String>> deleteImage(@PathVariable Long id,
                                                           @PathVariable Long imageId,
                                                           Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        propertyService.deleteImage(id, imageId, userId);
        return ResponseEntity.ok(Map.of("message", "Image deleted"));
    }

    @GetMapping("/admin/all")
    @Operation(summary = "Admin: list all properties", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<List<Property>> getAllForAdmin() {
        return ResponseEntity.ok(propertyService.getAllProperties());
    }

    @GetMapping("/admin/stats")
    @Operation(summary = "Admin: get property counts by status", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Map<String, Long>> getAdminStats() {
        return ResponseEntity.ok(propertyService.getAdminStats());
    }
}
