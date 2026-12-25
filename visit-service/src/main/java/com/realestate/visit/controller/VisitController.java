package com.realestate.visit.controller;

import com.realestate.visit.dto.RescheduleVisitRequest;
import com.realestate.visit.dto.ScheduleVisitRequest;
import com.realestate.visit.dto.UpdateVisitStatusRequest;
import com.realestate.visit.entity.SiteVisit;
import com.realestate.visit.service.VisitService;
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
@RequestMapping("/api/visits")
@Tag(name = "Site Visits", description = "Site visit scheduling and status workflow")
@SecurityRequirement(name = "bearerAuth")
public class VisitController {

    private final VisitService visitService;

    public VisitController(VisitService visitService) {
        this.visitService = visitService;
    }

    @PostMapping
    @Operation(summary = "Schedule a future site visit (CUSTOMER)")
    public ResponseEntity<SiteVisit> schedule(Authentication auth,
                                              @Valid @RequestBody ScheduleVisitRequest request) {
        Long customerId = (Long) auth.getPrincipal();
        return ResponseEntity.status(HttpStatus.CREATED).body(visitService.scheduleVisit(customerId, request));
    }

    @GetMapping("/my")
    @Operation(summary = "Get site visits scheduled by logged-in customer")
    public ResponseEntity<List<SiteVisit>> getMyVisits(Authentication auth) {
        Long customerId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(visitService.getMyVisits(customerId));
    }

    @PutMapping("/{id}/cancel")
    @Operation(summary = "Cancel a site visit (CUSTOMER)")
    public ResponseEntity<SiteVisit> cancel(@PathVariable Long id, Authentication auth) {
        Long customerId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(visitService.cancelVisit(id, customerId));
    }

    @GetMapping("/received")
    @Operation(summary = "Get visit requests received for logged-in agent/owner")
    public ResponseEntity<List<SiteVisit>> getReceivedVisits(Authentication auth) {
        Long listerId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(visitService.getReceivedVisits(listerId));
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "Approve, reject, or complete a visit (AGENT/OWNER)")
    public ResponseEntity<SiteVisit> updateStatus(@PathVariable Long id,
                                                  Authentication auth,
                                                  @Valid @RequestBody UpdateVisitStatusRequest request) {
        Long listerId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(visitService.updateVisitStatus(id, listerId, request));
    }

    @PutMapping("/{id}/reschedule")
    @Operation(summary = "Reschedule a visit date/time (AGENT/OWNER)")
    public ResponseEntity<SiteVisit> reschedule(@PathVariable Long id,
                                                Authentication auth,
                                                @Valid @RequestBody RescheduleVisitRequest request) {
        Long listerId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(visitService.rescheduleVisit(id, listerId, request));
    }

    @GetMapping("/admin/stats")
    @Operation(summary = "Admin: get site visit counts by status")
    public ResponseEntity<Map<String, Long>> getAdminStats() {
        return ResponseEntity.ok(visitService.getAdminStats());
    }
}
