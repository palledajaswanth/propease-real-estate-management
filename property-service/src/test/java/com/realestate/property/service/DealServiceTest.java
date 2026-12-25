package com.realestate.property.service;

import com.realestate.property.dto.DealRequest;
import com.realestate.property.dto.UserSummaryDto;
import com.realestate.property.entity.Deal;
import com.realestate.property.entity.ListingType;
import com.realestate.property.entity.Property;
import com.realestate.property.entity.PropertyStatus;
import com.realestate.property.exception.ApiException;
import com.realestate.property.repository.DealRepository;
import com.realestate.property.repository.PropertyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings({"rawtypes", "unchecked"})
class DealServiceTest {

    @Mock
    private DealRepository dealRepository;

    @Mock
    private PropertyRepository propertyRepository;

    @Mock
    private RestClient restClient;

    @Mock
    private RestClient.RequestHeadersUriSpec getUriSpec;

    @Mock
    private RestClient.RequestHeadersSpec getHeadersSpec;

    @Mock
    private RestClient.ResponseSpec responseSpec;

    private DealService dealService;

    @BeforeEach
    void setUp() {
        dealService = new DealService(dealRepository, propertyRepository, restClient);
        ReflectionTestUtils.setField(dealService, "userServiceUrl", "http://user-service");
        ReflectionTestUtils.setField(dealService, "internalApiKey", "test-internal-key");
    }

    @Test
    void recordDeal_saleProperty_marksPropertySold() {
        Property prop = new Property();
        prop.setId(3L);
        prop.setOwnerId(2L);
        prop.setTitle("2BHK Sale Flat");
        prop.setListingType(ListingType.SALE);
        prop.setStatus(PropertyStatus.AVAILABLE);

        UserSummaryDto cust = new UserSummaryDto();
        cust.setId(5L);
        cust.setFullName("Ananya Rao");

        when(propertyRepository.findById(3L)).thenReturn(Optional.of(prop));
        when(restClient.get()).thenReturn(getUriSpec);
        when(getUriSpec.uri(anyString())).thenReturn(getHeadersSpec);
        when(getHeadersSpec.header(anyString(), any(String[].class))).thenReturn(getHeadersSpec);
        when(getHeadersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(UserSummaryDto.class)).thenReturn(cust);
        when(dealRepository.save(any(Deal.class))).thenAnswer(inv -> {
            Deal d = inv.getArgument(0);
            d.setId(11L);
            return d;
        });

        DealRequest req = new DealRequest();
        req.setPropertyId(3L);
        req.setCustomerEmail("customer1@realestate.com");
        req.setAmount(5000000.0);
        req.setDealDate(LocalDate.now());

        Deal deal = dealService.recordDeal(2L, req);
        assertEquals(11L, deal.getId());
        assertEquals(PropertyStatus.SOLD, prop.getStatus());
        verify(propertyRepository).save(prop);
    }

    @Test
    void recordDeal_rentWithoutLeaseDates_throwsBadRequest() {
        Property prop = new Property();
        prop.setId(4L);
        prop.setOwnerId(2L);
        prop.setListingType(ListingType.RENT);
        prop.setStatus(PropertyStatus.AVAILABLE);
        when(propertyRepository.findById(4L)).thenReturn(Optional.of(prop));

        DealRequest req = new DealRequest();
        req.setPropertyId(4L);
        req.setCustomerEmail("customer1@realestate.com");
        req.setAmount(18000.0);
        req.setDealDate(LocalDate.now());

        ApiException ex = assertThrows(ApiException.class, () -> dealService.recordDeal(2L, req));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }
}
