package com.realestate.property.repository;

import com.realestate.property.entity.Deal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DealRepository extends JpaRepository<Deal, Long> {
    List<Deal> findByListerIdOrderByCreatedAtDesc(Long listerId);

    @Query("SELECT CASE WHEN COUNT(d) > 0 THEN true ELSE false END FROM Deal d WHERE d.property.id = :propertyId")
    boolean existsByPropertyId(@Param("propertyId") Long propertyId);
}
