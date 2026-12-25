package com.realestate.property.service;

import com.realestate.property.dto.PropertyRequest;
import com.realestate.property.dto.UserSummaryDto;
import com.realestate.property.entity.*;
import com.realestate.property.exception.ApiException;
import com.realestate.property.repository.DealRepository;
import com.realestate.property.repository.PropertyImageRepository;
import com.realestate.property.repository.PropertyRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class PropertyService {

    private static final Logger log = LoggerFactory.getLogger(PropertyService.class);
    private static final long MAX_FILE_BYTES = 2L * 1024L * 1024L; // 2 MB
    private static final int MAX_IMAGES_PER_PROPERTY = 5;

    private final PropertyRepository propertyRepository;
    private final PropertyImageRepository propertyImageRepository;
    private final DealRepository dealRepository;
    private final RestClient restClient;

    @Value("${app.upload-dir}")
    private String uploadDir;

    @Value("${services.user-url}")
    private String userServiceUrl;

    @Value("${services.enquiry-url:http://localhost:8085}")
    private String enquiryServiceUrl;

    @Value("${services.visit-url:http://localhost:8086}")
    private String visitServiceUrl;

    @Value("${internal.api-key}")
    private String internalApiKey;

    public PropertyService(PropertyRepository propertyRepository,
                           PropertyImageRepository propertyImageRepository,
                           DealRepository dealRepository,
                           RestClient restClient) {
        this.propertyRepository = propertyRepository;
        this.propertyImageRepository = propertyImageRepository;
        this.dealRepository = dealRepository;
        this.restClient = restClient;
    }

    public Property getById(Long id) {
        return propertyRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Property not found"));
    }

    public List<Property> getFeaturedProperties() {
        return propertyRepository.findByStatusOrderByCreatedAtDesc(PropertyStatus.AVAILABLE);
    }

    public List<Property> getSimilarProperties(Long id) {
        Property current = getById(id);
        return propertyRepository.findTop4ByCityIgnoreCaseAndLocalityIgnoreCaseAndStatusAndIdNot(
                current.getCity(), current.getLocality(), PropertyStatus.AVAILABLE, id);
    }

    public List<Property> getMyProperties(Long userId) {
        return propertyRepository.findByOwnerIdOrderByCreatedAtDesc(userId);
    }

    public List<Property> getAllProperties() {
        return propertyRepository.findAll();
    }

    public Property createProperty(Long userId, String role, PropertyRequest request) {
        Property property = new Property();
        property.setOwnerId(userId);
        property.setOwnerRole(role);

        // Fetch owner name/phone/agency from UserService
        try {
            String userUri = UriComponentsBuilder.fromUriString(userServiceUrl)
                    .pathSegment("internal", "users", String.valueOf(userId))
                    .toUriString();
            log.debug("Fetching lister details from UserService for userId={}", userId);
            UserSummaryDto user = restClient.get()
                    .uri(userUri)
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .body(UserSummaryDto.class);
            if (user != null) {
                property.setOwnerName(user.getFullName());
                property.setOwnerPhone(user.getPhone());
                property.setAgencyName(user.getAgencyName());
            }
        } catch (Exception ex) {
            log.warn("Could not fetch lister profile from UserService for userId={}, using role fallback", userId);
            property.setOwnerName(role);
        }

        applyRequestFields(property, request);
        property.setStatus(parseStatus(request.getStatus(), PropertyStatus.AVAILABLE));
        property.setCreatedAt(LocalDateTime.now());
        property.setUpdatedAt(LocalDateTime.now());

        Property saved = propertyRepository.save(property);
        log.info("Created property listing: propertyId={}, ownerId={}, listingType={}, city={}",
                saved.getId(), userId, saved.getListingType(), saved.getCity());
        return saved;
    }

    public Property updateProperty(Long id, Long userId, PropertyRequest request) {
        Property property = getById(id);
        checkOwnership(property, userId);

        applyRequestFields(property, request);
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            property.setStatus(parseStatus(request.getStatus(), property.getStatus()));
        }
        property.setUpdatedAt(LocalDateTime.now());

        Property saved = propertyRepository.save(property);
        log.info("Updated property listing: propertyId={}, ownerId={}, status={}", id, userId, saved.getStatus());
        return saved;
    }

    public Property updateStatus(Long id, Long userId, String statusStr) {
        Property property = getById(id);
        checkOwnership(property, userId);
        property.setStatus(parseStatus(statusStr, null));
        property.setUpdatedAt(LocalDateTime.now());
        Property saved = propertyRepository.save(property);
        log.info("Updated property status: propertyId={}, newStatus={}, actorId={}", id, saved.getStatus(), userId);
        return saved;
    }

    public Property updateStatusInternal(Long id, String statusStr) {
        Property property = getById(id);
        property.setStatus(parseStatus(statusStr, null));
        property.setUpdatedAt(LocalDateTime.now());
        Property saved = propertyRepository.save(property);
        log.info("Updated property status via internal API: propertyId={}, newStatus={}", id, saved.getStatus());
        return saved;
    }

    @Transactional
    public void deleteProperty(Long id, Long userId, String role) {
        Property property = getById(id);
        if (!"ADMIN".equals(role) && !property.getOwnerId().equals(userId)) {
            log.warn("Unauthorized delete attempt: propertyId={}, actorId={}, role={}", id, userId, role);
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only delete your own listings");
        }

        if (dealRepository.existsByPropertyId(id)) {
            log.warn("Blocked deletion of propertyId={} because recorded deals exist", id);
            throw new ApiException(HttpStatus.CONFLICT,
                    "Cannot delete this property because a sale or rental deal has already been recorded for it.");
        }

        propertyRepository.delete(property);
        log.info("Deleted property listing: propertyId={}, actorId={}, role={}", id, userId, role);

        // Clean up physical uploaded image folder for this property (seed folder is shared and preserved)
        Path propertyDir = Path.of(uploadDir, String.valueOf(id)).toAbsolutePath().normalize();
        if (Files.exists(propertyDir)) {
            try (var paths = Files.walk(propertyDir)) {
                paths.sorted(Comparator.reverseOrder())
                        .forEach(p -> {
                            try {
                                Files.deleteIfExists(p);
                            } catch (IOException ioEx) {
                                log.warn("Failed to delete image file path={}", p, ioEx);
                            }
                        });
            } catch (IOException ioEx) {
                log.warn("Failed to clean upload folder for propertyId={}", id, ioEx);
            }
        }

        // Best-effort cleanup of orphaned enquiries and site visits across services
        cleanupRelatedServiceRecords(enquiryServiceUrl, "enquiries", id);
        cleanupRelatedServiceRecords(visitServiceUrl, "visits", id);
    }

    private void cleanupRelatedServiceRecords(String baseUrl, String resource, Long propertyId) {
        try {
            String uri = UriComponentsBuilder.fromUriString(baseUrl)
                    .pathSegment("internal", resource, "property", String.valueOf(propertyId))
                    .toUriString();
            log.debug("Cleaning up orphaned {} for deleted propertyId={}", resource, propertyId);
            restClient.delete()
                    .uri(uri)
                    .header("X-Internal-Key", internalApiKey)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            log.warn("Could not clean up orphaned {} for propertyId={}: {}", resource, propertyId, ex.getMessage());
        }
    }

    @Transactional
    public List<PropertyImage> uploadImages(Long propertyId, Long userId, MultipartFile[] files) {
        Property property = getById(propertyId);
        checkOwnership(property, userId);

        if (files == null || files.length == 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please select at least one image file");
        }

        long existingCount = propertyImageRepository.countByPropertyId(propertyId);
        if (existingCount + files.length > MAX_IMAGES_PER_PROPERTY) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "A property can have at most 5 images. Current count: " + existingCount);
        }

        Path propertyDir = Path.of(uploadDir, String.valueOf(propertyId)).toAbsolutePath().normalize();
        try {
            Files.createDirectories(propertyDir);
        } catch (IOException e) {
            log.error("Could not create upload directory for propertyId={}", propertyId, e);
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not create upload folder");
        }

        List<PropertyImage> savedImages = new ArrayList<>();
        int order = (int) existingCount + 1;

        for (MultipartFile file : files) {
            if (file.isEmpty()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Empty file cannot be uploaded");
            }
            if (file.getSize() > MAX_FILE_BYTES) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "File '" + file.getOriginalFilename() + "' exceeds the 2 MB limit");
            }

            String ext = validateAndGetExtension(file);
            String savedFileName = UUID.randomUUID() + "." + ext;
            Path targetPath = propertyDir.resolve(savedFileName);

            try {
                file.transferTo(targetPath.toFile());
            } catch (IOException e) {
                log.error("Failed saving uploaded image for propertyId={}", propertyId, e);
                throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to save image file");
            }

            PropertyImage img = new PropertyImage();
            img.setProperty(property);
            img.setFileName(savedFileName);
            img.setImageUrl("/uploads/" + propertyId + "/" + savedFileName);
            img.setDisplayOrder(order++);
            savedImages.add(propertyImageRepository.save(img));
        }

        log.info("Uploaded {} image(s) for propertyId={}, ownerId={}", savedImages.size(), propertyId, userId);
        return savedImages;
    }

    @Transactional
    public void deleteImage(Long propertyId, Long imageId, Long userId) {
        Property property = getById(propertyId);
        checkOwnership(property, userId);

        PropertyImage image = propertyImageRepository.findById(imageId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Image not found"));

        if (!image.getProperty().getId().equals(propertyId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Image does not belong to this property");
        }

        // Remove from parent collection so Hibernate orphanRemoval works cleanly
        property.getImages().removeIf(img -> img.getId().equals(imageId));
        propertyImageRepository.delete(image);

        // Delete local file if it is inside property folder (not shared seed folder)
        if (image.getImageUrl() != null && image.getImageUrl().startsWith("/uploads/" + propertyId + "/")) {
            try {
                Path filePath = Path.of(uploadDir, String.valueOf(propertyId), image.getFileName());
                Files.deleteIfExists(filePath);
            } catch (IOException ignored) {
            }
        }
    }

    public Map<String, Long> getAdminStats() {
        Map<String, Long> stats = new LinkedHashMap<>();
        stats.put("AVAILABLE", propertyRepository.countByStatus(PropertyStatus.AVAILABLE));
        stats.put("RESERVED", propertyRepository.countByStatus(PropertyStatus.RESERVED));
        stats.put("SOLD", propertyRepository.countByStatus(PropertyStatus.SOLD));
        stats.put("RENTED", propertyRepository.countByStatus(PropertyStatus.RENTED));
        stats.put("total", propertyRepository.count());
        return stats;
    }

    private void checkOwnership(Property property, Long userId) {
        if (!property.getOwnerId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only modify your own listings");
        }
    }

    private void applyRequestFields(Property property, PropertyRequest request) {
        property.setTitle(request.getTitle().trim());
        property.setDescription(request.getDescription() != null ? request.getDescription().trim() : "");
        property.setPropertyType(parsePropertyType(request.getPropertyType()));
        property.setListingType(parseListingType(request.getListingType()));
        property.setBhk(request.getBhk() != null ? request.getBhk() : 0);
        property.setAreaSqft(request.getAreaSqft());
        property.setPrice(request.getPrice());
        property.setAmenities(request.getAmenities() != null ? request.getAmenities().trim() : "");
        property.setCity(request.getCity().trim());
        property.setLocality(request.getLocality().trim());
        property.setAddress(request.getAddress().trim());
        property.setPincode(request.getPincode().trim());
        property.setLatitude(request.getLatitude() != null ? request.getLatitude() : 16.5062);
        property.setLongitude(request.getLongitude() != null ? request.getLongitude() : 80.6480);
    }

    private PropertyType parsePropertyType(String value) {
        try {
            return PropertyType.valueOf(value.trim().toUpperCase());
        } catch (Exception e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid property type. Use APARTMENT, HOUSE, VILLA, or PLOT");
        }
    }

    private ListingType parseListingType(String value) {
        try {
            return ListingType.valueOf(value.trim().toUpperCase());
        } catch (Exception e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid listing type. Use SALE or RENT");
        }
    }

    private PropertyStatus parseStatus(String value, PropertyStatus defaultStatus) {
        if (value == null || value.isBlank()) {
            if (defaultStatus != null) return defaultStatus;
            throw new ApiException(HttpStatus.BAD_REQUEST, "Status is required");
        }
        try {
            return PropertyStatus.valueOf(value.trim().toUpperCase());
        } catch (Exception e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status. Use AVAILABLE, RESERVED, SOLD, or RENTED");
        }
    }

    private String validateAndGetExtension(MultipartFile file) {
        String contentType = file.getContentType();
        String original = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase() : "";

        boolean validType = "image/jpeg".equalsIgnoreCase(contentType)
                || "image/jpg".equalsIgnoreCase(contentType)
                || "image/png".equalsIgnoreCase(contentType);
        boolean validExt = original.endsWith(".jpg") || original.endsWith(".jpeg") || original.endsWith(".png");

        if (!validType || !validExt) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only JPG and PNG image files are allowed");
        }

        return original.endsWith(".png") ? "png" : "jpg";
    }
}
