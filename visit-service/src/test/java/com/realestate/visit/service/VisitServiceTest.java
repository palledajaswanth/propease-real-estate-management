package com.realestate.visit.service;

import com.realestate.visit.dto.*;
import com.realestate.visit.entity.SiteVisit;
import com.realestate.visit.entity.VisitStatus;
import com.realestate.visit.event.VisitEvent;
import com.realestate.visit.exception.ApiException;
import com.realestate.visit.repository.SiteVisitRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings({"rawtypes", "unchecked"})
class VisitServiceTest {

    @Mock
    private SiteVisitRepository siteVisitRepository;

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
    private KafkaTemplate<String, VisitEvent> kafkaTemplate;

    private VisitService visitService;

    @BeforeEach
    void setUp() {
        visitService = new VisitService(siteVisitRepository, restClient, kafkaTemplate);
        ReflectionTestUtils.setField(visitService, "propertyServiceUrl", "http://property-service");
        ReflectionTestUtils.setField(visitService, "userServiceUrl", "http://user-service");
        ReflectionTestUtils.setField(visitService, "visitEventsTopic", "visit-events");
        ReflectionTestUtils.setField(visitService, "internalApiKey", "test-internal-key");
    }

    @Test
    void scheduleVisit_pastDate_throwsBadRequest() {
        ScheduleVisitRequest req = new ScheduleVisitRequest();
        req.setPropertyId(1L);
        req.setVisitDate(LocalDate.now().minusDays(1));
        req.setVisitTime(LocalTime.of(10, 0));

        ApiException ex = assertThrows(ApiException.class, () -> visitService.scheduleVisit(5L, req));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verifyNoInteractions(siteVisitRepository);
    }

    @Test
    void scheduleVisit_validFutureDate_savesAndPublishesKafkaEvent() {
        PropertySummaryDto prop = new PropertySummaryDto();
        prop.setId(1L);
        prop.setOwnerId(2L);
        prop.setTitle("2BHK in Benz Circle");
        prop.setStatus("AVAILABLE");

        when(restClient.get()).thenReturn(getUriSpec);
        when(getUriSpec.uri(contains("/internal/properties/"))).thenReturn(propHeadersSpec);
        when(propHeadersSpec.header(anyString(), any(String[].class))).thenReturn(propHeadersSpec);
        when(propHeadersSpec.retrieve()).thenReturn(propResponseSpec);
        when(propResponseSpec.body(PropertySummaryDto.class)).thenReturn(prop);

        when(getUriSpec.uri(contains("/internal/users/"))).thenReturn(userHeadersSpec);
        when(userHeadersSpec.header(anyString(), any(String[].class))).thenReturn(userHeadersSpec);
        when(userHeadersSpec.retrieve()).thenReturn(userResponseSpec);
        when(userResponseSpec.body(UserSummaryDto.class)).thenReturn(null);

        when(siteVisitRepository.save(any(SiteVisit.class))).thenAnswer(inv -> {
            SiteVisit v = inv.getArgument(0);
            v.setId(9L);
            return v;
        });
        when(kafkaTemplate.send(eq("visit-events"), eq("9"), any(VisitEvent.class)))
                .thenReturn(CompletableFuture.completedFuture(null));

        ScheduleVisitRequest req = new ScheduleVisitRequest();
        req.setPropertyId(1L);
        req.setVisitDate(LocalDate.now().plusDays(2));
        req.setVisitTime(LocalTime.of(11, 0));

        SiteVisit saved = visitService.scheduleVisit(5L, req);
        assertEquals(VisitStatus.REQUESTED, saved.getStatus());
        verify(kafkaTemplate).send(eq("visit-events"), eq("9"), any(VisitEvent.class));
    }

    @Test
    void updateVisitStatus_approveConflict_throws409() {
        SiteVisit visit = new SiteVisit();
        visit.setId(9L);
        visit.setPropertyId(1L);
        visit.setListerId(2L);
        visit.setVisitDate(LocalDate.now().plusDays(2));
        visit.setVisitTime(LocalTime.of(11, 0));
        visit.setStatus(VisitStatus.REQUESTED);

        when(siteVisitRepository.findById(9L)).thenReturn(Optional.of(visit));
        when(siteVisitRepository.existsByPropertyIdAndVisitDateAndVisitTimeAndStatusAndIdNot(
                1L, visit.getVisitDate(), visit.getVisitTime(), VisitStatus.APPROVED, 9L)).thenReturn(true);

        UpdateVisitStatusRequest req = new UpdateVisitStatusRequest();
        req.setStatus("APPROVED");

        ApiException ex = assertThrows(ApiException.class, () -> visitService.updateVisitStatus(9L, 2L, req));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }
}
