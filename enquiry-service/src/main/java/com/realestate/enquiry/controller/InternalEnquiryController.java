package com.realestate.enquiry.controller;

import com.realestate.enquiry.service.EnquiryService;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Hidden
@RestController
@RequestMapping("/internal/enquiries")
public class InternalEnquiryController {

    private final EnquiryService enquiryService;

    public InternalEnquiryController(EnquiryService enquiryService) {
        this.enquiryService = enquiryService;
    }

    @DeleteMapping("/property/{propertyId}")
    public ResponseEntity<Map<String, String>> deleteByPropertyId(@PathVariable Long propertyId) {
        enquiryService.deleteByPropertyId(propertyId);
        return ResponseEntity.ok(Map.of("message", "Orphaned enquiries removed"));
    }
}
