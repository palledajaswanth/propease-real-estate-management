package com.realestate.visit.controller;

import com.realestate.visit.service.VisitService;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Hidden
@RestController
@RequestMapping("/internal/visits")
public class InternalVisitController {

    private final VisitService visitService;

    public InternalVisitController(VisitService visitService) {
        this.visitService = visitService;
    }

    @DeleteMapping("/property/{propertyId}")
    public ResponseEntity<Map<String, String>> deleteByPropertyId(@PathVariable Long propertyId) {
        visitService.deleteByPropertyId(propertyId);
        return ResponseEntity.ok(Map.of("message", "Orphaned visits removed"));
    }
}
