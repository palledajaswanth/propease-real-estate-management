package com.realestate.property.service;

import com.realestate.property.dto.PropertyRequest;
import com.realestate.property.dto.UserSummaryDto;
import com.realestate.property.entity.ListingType;
import com.realestate.property.entity.Property;
import com.realestate.property.entity.PropertyStatus;
import com.realestate.property.entity.PropertyType;
import com.realestate.property.exception.ApiException;
import com.realestate.property.repository.DealRepository;
import com.realestate.property.repository.PropertyImageRepository;
import com.realestate.property.repository.PropertyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings({"rawtypes", "unchecked"})
class PropertyServiceTest {

    @Mock
    private PropertyRepository propertyRepository;

    @Mock
    private PropertyImageRepository propertyImageRepository;

    @Mock
    private DealRepository dealRepository;

    @Mock
    private RestClient restClient;

    @Mock
    private RestClient.RequestHeadersUriSpec getUriSpec;

    @Mock
    private RestClient.RequestHeadersSpec getHeadersSpec;

    @Mock
    private RestClient.ResponseSpec responseSpec;

    private PropertyService propertyService;

    @BeforeEach
    void setUp() {
        propertyService = new PropertyService(propertyRepository, propertyImageRepository, dealRepository, restClient);
        ReflectionTestUtils.setField(propertyService, "uploadDir", System.getProperty("java.io.tmpdir") + "/propease-test-uploads");
        ReflectionTestUtils.setField(propertyService, "userServiceUrl", "http://user-service");
        ReflectionTestUtils.setField(propertyService, "enquiryServiceUrl", "http://enquiry-service");
        ReflectionTestUtils.setField(propertyService, "visitServiceUrl", "http://visit-service");
        ReflectionTestUtils.setField(propertyService, "internalApiKey", "test-internal-key");
    }

    @Test
    void createProperty_fetchesOwnerDetailsAndSavesAsAvailable() {
        UserSummaryDto lister = new UserSummaryDto();
        lister.setFullName("Ravi Kumar");
        lister.setPhone("9876543210");
        lister.setAgencyName("Vijayawada Homes");

        when(restClient.get()).thenReturn(getUriSpec);
        when(getUriSpec.uri(anyString())).thenReturn(getHeadersSpec);
        when(getHeadersSpec.header(anyString(), any(String[].class))).thenReturn(getHeadersSpec);
        when(getHeadersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(UserSummaryDto.class)).thenReturn(lister);
        when(propertyRepository.save(any(Property.class))).thenAnswer(inv -> {
            Property p = inv.getArgument(0);
            p.setId(1L);
            return p;
        });

        PropertyRequest req = new PropertyRequest();
        req.setTitle("2BHK Flat in Benz Circle");
        req.setPropertyType("APARTMENT");
        req.setListingType("SALE");
        req.setBhk(2);
        req.setAreaSqft(1200.0);
        req.setPrice(5200000.0);
        req.setCity("Vijayawada");
        req.setLocality("Benz Circle");
        req.setAddress("MG Road");
        req.setPincode("520010");

        Property saved = propertyService.createProperty(2L, "AGENT", req);
        assertEquals(1L, saved.getId());
        assertEquals("Ravi Kumar", saved.getOwnerName());
        assertEquals(PropertyStatus.AVAILABLE, saved.getStatus());
        assertEquals(ListingType.SALE, saved.getListingType());
        assertEquals(PropertyType.APARTMENT, saved.getPropertyType());
    }

    @Test
    void updateProperty_wrongOwner_throwsForbidden() {
        Property existing = new Property();
        existing.setId(1L);
        existing.setOwnerId(2L);
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(existing));

        ApiException ex = assertThrows(ApiException.class,
                () -> propertyService.updateProperty(1L, 99L, new PropertyRequest()));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    void deleteProperty_withExistingDeal_throwsConflict409() {
        Property existing = new Property();
        existing.setId(1L);
        existing.setOwnerId(2L);
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(dealRepository.existsByPropertyId(1L)).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class,
                () -> propertyService.deleteProperty(1L, 2L, "AGENT"));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(propertyRepository, never()).delete(any());
    }
}
