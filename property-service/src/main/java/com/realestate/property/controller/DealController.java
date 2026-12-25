package com.realestate.property.controller;

import com.realestate.property.dto.DealRequest;
import com.realestate.property.entity.Deal;
import com.realestate.property.service.DealService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/deals")
@Tag(name = "Deals", description = "Sale and rental deal management (AGENT/OWNER)")
@SecurityRequirement(name = "bearerAuth")
public class DealController {

    private final DealService dealService;

    public DealController(DealService dealService) {
        this.dealService = dealService;
    }

    @PostMapping
    @Operation(summary = "Record a sale or rental deal")
    public ResponseEntity<Deal> recordDeal(Authentication auth,
                                           @Valid @RequestBody DealRequest request) {
        Long listerId = (Long) auth.getPrincipal();
        return ResponseEntity.status(HttpStatus.CREATED).body(dealService.recordDeal(listerId, request));
    }

    @GetMapping("/my")
    @Operation(summary = "Get deals recorded by logged-in agent/owner")
    public ResponseEntity<List<Deal>> getMyDeals(Authentication auth) {
        Long listerId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(dealService.getMyDeals(listerId));
    }
}
