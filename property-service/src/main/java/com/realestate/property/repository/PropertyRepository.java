package com.realestate.property.repository;

import com.realestate.property.entity.Property;
import com.realestate.property.entity.PropertyStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PropertyRepository extends JpaRepository<Property, Long> {
    List<Property> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);
    List<Property> findByStatusOrderByCreatedAtDesc(PropertyStatus status);
    List<Property> findTop4ByCityIgnoreCaseAndLocalityIgnoreCaseAndStatusAndIdNot(
            String city, String locality, PropertyStatus status, Long id);
    boolean existsByTitle(String title);
    long countByStatus(PropertyStatus status);
}
