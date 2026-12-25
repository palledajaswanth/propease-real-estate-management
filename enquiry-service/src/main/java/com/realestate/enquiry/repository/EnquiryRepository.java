package com.realestate.enquiry.repository;

import com.realestate.enquiry.entity.Enquiry;
import com.realestate.enquiry.entity.EnquiryStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EnquiryRepository extends JpaRepository<Enquiry, Long> {
    List<Enquiry> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<Enquiry> findByListerIdOrderByCreatedAtDesc(Long listerId);
    long countByStatus(EnquiryStatus status);
    void deleteByPropertyId(Long propertyId);
}
