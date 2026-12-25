package com.realestate.property.repository;

import com.realestate.property.entity.PropertyImage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PropertyImageRepository extends JpaRepository<PropertyImage, Long> {
    long countByPropertyId(Long propertyId);
}
