package com.realestate.enquiry.controller;

import com.realestate.enquiry.dto.CreateEnquiryRequest;
import com.realestate.enquiry.dto.ReplyEnquiryRequest;
import com.realestate.enquiry.entity.Enquiry;
import com.realestate.enquiry.service.EnquiryService;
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
@RequestMapping("/api/enquiries")
@Tag(name = "Enquiries", description = "Customer enquiries and lister replies")
@SecurityRequirement(name = "bearerAuth")
public class EnquiryController {

    private final EnquiryService enquiryService;

    public EnquiryController(EnquiryService enquiryService) {
        this.enquiryService = enquiryService;
    }

    @PostMapping
    @Operation(summary = "Submit a property enquiry (CUSTOMER)")
    public ResponseEntity<Enquiry> create(Authentication auth,
                                          @Valid @RequestBody CreateEnquiryRequest request) {
        Long customerId = (Long) auth.getPrincipal();
        return ResponseEntity.status(HttpStatus.CREATED).body(enquiryService.createEnquiry(customerId, request));
    }

    @GetMapping("/my")
    @Operation(summary = "Get enquiries submitted by logged-in customer")
    public ResponseEntity<List<Enquiry>> getMyEnquiries(Authentication auth) {
        Long customerId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(enquiryService.getMyEnquiries(customerId));
    }

    @GetMapping("/received")
    @Operation(summary = "Get enquiries received for logged-in agent/owner properties")
    public ResponseEntity<List<Enquiry>> getReceivedEnquiries(Authentication auth) {
        Long listerId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(enquiryService.getReceivedEnquiries(listerId));
    }

    @PutMapping("/{id}/reply")
    @Operation(summary = "Reply to an enquiry (AGENT/OWNER)")
    public ResponseEntity<Enquiry> reply(@PathVariable Long id,
                                         Authentication auth,
                                         @Valid @RequestBody ReplyEnquiryRequest request) {
        Long listerId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(enquiryService.replyEnquiry(id, listerId, request.getReply()));
    }

    @PutMapping("/{id}/close")
    @Operation(summary = "Close an enquiry (AGENT/OWNER)")
    public ResponseEntity<Enquiry> close(@PathVariable Long id, Authentication auth) {
        Long listerId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(enquiryService.closeEnquiry(id, listerId));
    }

    @GetMapping("/admin/stats")
    @Operation(summary = "Admin: get enquiry counts by status")
    public ResponseEntity<Map<String, Long>> getAdminStats() {
        return ResponseEntity.ok(enquiryService.getAdminStats());
    }
}
