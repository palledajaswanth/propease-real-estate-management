package com.realestate.search.controller;

import com.realestate.search.dto.PropertyDto;
import com.realestate.search.service.SearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/search")
@Validated
@Tag(name = "Search", description = "Public property search and filtering")
public class SearchController {

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping
    @Operation(summary = "Search available properties with filters and sorting (public)")
    public ResponseEntity<List<PropertyDto>> search(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String locality,
            @RequestParam(required = false) String listingType,
            @RequestParam(required = false) String propertyType,
            @RequestParam(required = false) @Min(value = 0, message = "BHK cannot be negative") Integer bhk,
            @RequestParam(required = false) @PositiveOrZero(message = "Minimum price cannot be negative") Double minPrice,
            @RequestParam(required = false) @PositiveOrZero(message = "Maximum price cannot be negative") Double maxPrice,
            @RequestParam(required = false, defaultValue = "newest") String sortBy) {

        return ResponseEntity.ok(
                searchService.search(city, locality, listingType, propertyType, bhk, minPrice, maxPrice, sortBy)
        );
    }
}
