package com.realestate.enquiry.service;

import com.realestate.enquiry.dto.CreateEnquiryRequest;
import com.realestate.enquiry.dto.PropertySummaryDto;
import com.realestate.enquiry.dto.UserSummaryDto;
import com.realestate.enquiry.entity.Enquiry;
import com.realestate.enquiry.entity.EnquiryStatus;
import com.realestate.enquiry.event.EnquiryEvent;
import com.realestate.enquiry.exception.ApiException;
import com.realestate.enquiry.repository.EnquiryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings({"rawtypes", "unchecked"})
class EnquiryServiceTest {

    @Mock
    private EnquiryRepository enquiryRepository;

    @Mock
    private RestClient restClient;

    @Mock
    private RestClient.RequestHeadersUriSpec getUriSpec;

    @Mock
    private RestClient.RequestHeadersSpec propHeadersSpec;

    @Mock
    private RestClient.RequestHeadersSpec userHeadersSpec;

    @Mock
    private RestClient.ResponseSpec propResponseSpec;

    @Mock
    private RestClient.ResponseSpec userResponseSpec;

    @Mock
    private KafkaTemplate<String, EnquiryEvent> kafkaTemplate;

    private EnquiryService enquiryService;

    @BeforeEach
    void setUp() {
        enquiryService = new EnquiryService(enquiryRepository, restClient, kafkaTemplate);
        ReflectionTestUtils.setField(enquiryService, "propertyServiceUrl", "http://property-service");
        ReflectionTestUtils.setField(enquiryService, "userServiceUrl", "http://user-service");
        ReflectionTestUtils.setField(enquiryService, "enquiryEventsTopic", "enquiry-events");
        ReflectionTestUtils.setField(enquiryService, "internalApiKey", "test-internal-key");
    }

    private void stubPropertyAndUser(PropertySummaryDto prop, UserSummaryDto cust) {
        when(restClient.get()).thenReturn(getUriSpec);
        when(getUriSpec.uri(contains("/internal/properties/"))).thenReturn(propHeadersSpec);
        when(propHeadersSpec.header(anyString(), any(String[].class))).thenReturn(propHeadersSpec);
        when(propHeadersSpec.retrieve()).thenReturn(propResponseSpec);
        when(propResponseSpec.body(PropertySummaryDto.class)).thenReturn(prop);

        when(getUriSpec.uri(contains("/internal/users/"))).thenReturn(userHeadersSpec);
        when(userHeadersSpec.header(anyString(), any(String[].class))).thenReturn(userHeadersSpec);
        when(userHeadersSpec.retrieve()).thenReturn(userResponseSpec);
        when(userResponseSpec.body(UserSummaryDto.class)).thenReturn(cust);
    }

    @Test
    void createEnquiry_savesAndPublishesKafkaEvent() {
        PropertySummaryDto prop = new PropertySummaryDto();
        prop.setId(1L);
        prop.setOwnerId(2L);
        prop.setTitle("2BHK in Benz Circle");

        UserSummaryDto cust = new UserSummaryDto();
        cust.setFullName("Ananya Rao");
        cust.setEmail("customer1@realestate.com");

        stubPropertyAndUser(prop, cust);
        when(enquiryRepository.save(any(Enquiry.class))).thenAnswer(inv -> {
            Enquiry e = inv.getArgument(0);
            e.setId(7L);
            return e;
        });
        when(kafkaTemplate.send(eq("enquiry-events"), eq("7"), any(EnquiryEvent.class)))
                .thenReturn(CompletableFuture.completedFuture(null));

        CreateEnquiryRequest req = new CreateEnquiryRequest();
        req.setPropertyId(1L);
        req.setMessage("Is parking covered?");

        Enquiry saved = enquiryService.createEnquiry(5L, req);
        assertEquals(7L, saved.getId());
        assertEquals(EnquiryStatus.NEW, saved.getStatus());
        verify(kafkaTemplate).send(eq("enquiry-events"), eq("7"), any(EnquiryEvent.class));
    }

    @Test
    void createEnquiry_whenKafkaFails_stillSavesEnquiry() {
        PropertySummaryDto prop = new PropertySummaryDto();
        prop.setId(1L);
        prop.setOwnerId(2L);
        prop.setTitle("2BHK Flat");

        stubPropertyAndUser(prop, null);
        when(enquiryRepository.save(any(Enquiry.class))).thenAnswer(inv -> {
            Enquiry e = inv.getArgument(0);
            e.setId(8L);
            return e;
        });
        when(kafkaTemplate.send(eq("enquiry-events"), eq("8"), any(EnquiryEvent.class)))
                .thenThrow(new RuntimeException("Kafka offline"));

        CreateEnquiryRequest req = new CreateEnquiryRequest();
        req.setPropertyId(1L);
        req.setMessage("Available?");

        Enquiry saved = enquiryService.createEnquiry(5L, req);
        assertEquals(8L, saved.getId());
    }

    @Test
    void replyEnquiry_wrongLister_throwsForbidden() {
        Enquiry enquiry = new Enquiry();
        enquiry.setId(7L);
        enquiry.setListerId(2L);
        enquiry.setStatus(EnquiryStatus.NEW);
        when(enquiryRepository.findById(7L)).thenReturn(Optional.of(enquiry));

        ApiException ex = assertThrows(ApiException.class,
                () -> enquiryService.replyEnquiry(7L, 99L, "Reply"));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }
}
