package com.realestate.property.controller;

import com.realestate.property.entity.Property;
import com.realestate.property.service.PropertyService;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Hidden
@RestController
@RequestMapping("/internal/properties")
public class InternalPropertyController {

    private final PropertyService propertyService;

    public InternalPropertyController(PropertyService propertyService) {
        this.propertyService = propertyService;
    }

    @GetMapping
    public ResponseEntity<List<Property>> getAll() {
        return ResponseEntity.ok(propertyService.getAllProperties());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Property> getById(@PathVariable Long id) {
        return ResponseEntity.ok(propertyService.getById(id));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<Property> updateStatusInternal(@PathVariable Long id,
                                                         @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(propertyService.updateStatusInternal(id, body.get("status")));
    }
}
