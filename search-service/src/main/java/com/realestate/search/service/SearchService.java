package com.realestate.search.service;

import com.realestate.search.dto.PropertyDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class SearchService {

    private static final Logger log = LoggerFactory.getLogger(SearchService.class);

    private final RestClient restClient;

    @Value("${services.property-url}")
    private String propertyServiceUrl;

    @Value("${internal.api-key}")
    private String internalApiKey;

    public SearchService(RestClient restClient) {
        this.restClient = restClient;
    }

    public List<PropertyDto> search(String city,
                                    String locality,
                                    String listingType,
                                    String propertyType,
                                    Integer bhk,
                                    Double minPrice,
                                    Double maxPrice,
                                    String sortBy) {

        String uri = UriComponentsBuilder.fromUriString(propertyServiceUrl)
                .path("/internal/properties")
                .toUriString();
        log.debug("Search request: city={}, locality={}, listingType={}, propertyType={}, bhk={}, sortBy={}",
                city, locality, listingType, propertyType, bhk, sortBy);
        List<PropertyDto> allProperties = restClient.get()
                .uri(uri)
                .header("X-Internal-Key", internalApiKey)
                .retrieve()
                .body(new ParameterizedTypeReference<List<PropertyDto>>() {});

        if (allProperties == null) {
            log.warn("PropertyService returned null property list to SearchService");
            return List.of();
        }

        // Normalize BUY -> SALE so either "BUY" or "SALE" works cleanly
        String normalizedListingType = normalizeListingType(listingType);

        List<PropertyDto> filtered = new ArrayList<>();
        for (PropertyDto p : allProperties) {
            // Only return AVAILABLE properties
            if (!"AVAILABLE".equalsIgnoreCase(p.getStatus())) {
                continue;
            }
            if (hasText(city) && !containsIgnoreCase(p.getCity(), city)) {
                continue;
            }
            if (hasText(locality) && !containsIgnoreCase(p.getLocality(), locality)) {
                continue;
            }
            if (normalizedListingType != null && !normalizedListingType.equalsIgnoreCase(p.getListingType())) {
                continue;
            }
            if (hasText(propertyType) && !propertyType.trim().equalsIgnoreCase(p.getPropertyType())) {
                continue;
            }
            if (bhk != null && (p.getBhk() == null || !bhk.equals(p.getBhk()))) {
                continue;
            }
            if (minPrice != null && (p.getPrice() == null || p.getPrice() < minPrice)) {
                continue;
            }
            if (maxPrice != null && (p.getPrice() == null || p.getPrice() > maxPrice)) {
                continue;
            }
            filtered.add(p);
        }

        // Sort by price or newest
        if ("price_asc".equalsIgnoreCase(sortBy)) {
            filtered.sort(Comparator.comparing(PropertyDto::getPrice, Comparator.nullsLast(Double::compareTo)));
        } else if ("price_desc".equalsIgnoreCase(sortBy)) {
            filtered.sort(Comparator.comparing(PropertyDto::getPrice, Comparator.nullsLast(Double::compareTo)).reversed());
        } else {
            filtered.sort(Comparator.comparing(PropertyDto::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())).reversed());
        }

        log.info("Search completed: matched {} available properties out of {}", filtered.size(), allProperties.size());
        return filtered;
    }

    private String normalizeListingType(String listingType) {
        if (!hasText(listingType)) {
            return null;
        }
        String trimmed = listingType.trim().toUpperCase();
        if ("BUY".equals(trimmed) || "SALE".equals(trimmed)) {
            return "SALE";
        }
        if ("RENT".equals(trimmed)) {
            return "RENT";
        }
        return trimmed;
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private boolean containsIgnoreCase(String source, String target) {
        if (source == null) {
            return false;
        }
        return source.toLowerCase().contains(target.trim().toLowerCase());
    }
}
