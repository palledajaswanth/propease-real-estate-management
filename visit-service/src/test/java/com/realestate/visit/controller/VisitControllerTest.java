package com.realestate.visit.controller;

import com.realestate.visit.config.JwtUtil;
import com.realestate.visit.config.SecurityConfig;
import com.realestate.visit.dto.ScheduleVisitRequest;
import com.realestate.visit.entity.SiteVisit;
import com.realestate.visit.entity.VisitStatus;
import com.realestate.visit.service.VisitService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = VisitController.class)
@Import({SecurityConfig.class, JwtUtil.class})
class VisitControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private VisitService visitService;

    @Test
    void getMyVisits_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/visits/my"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void scheduleVisit_customer_returns201() throws Exception {
        SiteVisit visit = new SiteVisit();
        visit.setId(4L);
        visit.setStatus(VisitStatus.REQUESTED);

        when(visitService.scheduleVisit(eq(5L), any(ScheduleVisitRequest.class))).thenReturn(visit);

        var auth = new UsernamePasswordAuthenticationToken(5L, null,
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")));

        String futureDate = LocalDate.now().plusDays(3).toString();
        String json = "{\"propertyId\":1,\"visitDate\":\"" + futureDate + "\",\"visitTime\":\"11:00:00\"}";

        mockMvc.perform(post("/api/visits")
                        .with(authentication(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("REQUESTED"));
    }

    @Test
    void approveVisit_customerRole_returns403() throws Exception {
        var auth = new UsernamePasswordAuthenticationToken(5L, null,
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")));

        mockMvc.perform(put("/api/visits/4/status")
                        .with(authentication(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APPROVED\"}"))
                .andExpect(status().isForbidden());
    }
}
