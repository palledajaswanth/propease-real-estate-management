package com.realestate.search.service;

import com.realestate.search.dto.PropertyDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings({"rawtypes", "unchecked"})
class SearchServiceTest {

    @Mock
    private RestClient restClient;

    @Mock
    private RestClient.RequestHeadersUriSpec getUriSpec;

    @Mock
    private RestClient.RequestHeadersSpec getHeadersSpec;

    @Mock
    private RestClient.ResponseSpec responseSpec;

    private SearchService searchService;

    @BeforeEach
    void setUp() {
        searchService = new SearchService(restClient);
        ReflectionTestUtils.setField(searchService, "propertyServiceUrl", "http://property-service");
        ReflectionTestUtils.setField(searchService, "internalApiKey", "test-internal-key");
    }

    private PropertyDto buildProperty(Long id, String city, String locality, String listingType,
                                      String propType, int bhk, double price, String status) {
        PropertyDto dto = new PropertyDto();
        dto.setId(id);
        dto.setCity(city);
        dto.setLocality(locality);
        dto.setListingType(listingType);
        dto.setPropertyType(propType);
        dto.setBhk(bhk);
        dto.setPrice(price);
        dto.setStatus(status);
        dto.setCreatedAt(LocalDateTime.now().minusDays(id));
        return dto;
    }

    @Test
    void search_filtersOutSoldAndMatchesCityBuy2BhkSortedByPriceAsc() {
        PropertyDto p1 = buildProperty(1L, "Vijayawada", "Benz Circle", "SALE", "APARTMENT", 2, 5500000, "AVAILABLE");
        PropertyDto p2 = buildProperty(2L, "Vijayawada", "Patamata", "SALE", "APARTMENT", 2, 4800000, "AVAILABLE");
        PropertyDto sold = buildProperty(3L, "Vijayawada", "Gunadala", "SALE", "APARTMENT", 2, 4000000, "SOLD");
        PropertyDto rent = buildProperty(4L, "Vijayawada", "Patamata", "RENT", "APARTMENT", 2, 16000, "AVAILABLE");

        when(restClient.get()).thenReturn(getUriSpec);
        when(getUriSpec.uri(anyString())).thenReturn(getHeadersSpec);
        when(getHeadersSpec.header(anyString(), any(String[].class))).thenReturn(getHeadersSpec);
        when(getHeadersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(any(ParameterizedTypeReference.class)))
                .thenReturn(List.of(p1, p2, sold, rent));

        List<PropertyDto> results = searchService.search(
                "Vijayawada", null, "BUY", "APARTMENT", 2, 4500000.0, 6000000.0, "price_asc");

        assertEquals(2, results.size());
        assertEquals(2L, results.get(0).getId());
        assertEquals(1L, results.get(1).getId());
    }
}
