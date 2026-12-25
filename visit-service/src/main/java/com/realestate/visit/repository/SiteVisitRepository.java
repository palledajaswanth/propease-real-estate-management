package com.realestate.visit.repository;

import com.realestate.visit.entity.SiteVisit;
import com.realestate.visit.entity.VisitStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface SiteVisitRepository extends JpaRepository<SiteVisit, Long> {
    List<SiteVisit> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<SiteVisit> findByListerIdOrderByCreatedAtDesc(Long listerId);
    boolean existsByPropertyIdAndVisitDateAndVisitTimeAndStatusAndIdNot(
            Long propertyId, LocalDate visitDate, LocalTime visitTime, VisitStatus status, Long id);
    long countByStatus(VisitStatus status);
    void deleteByPropertyId(Long propertyId);
}
