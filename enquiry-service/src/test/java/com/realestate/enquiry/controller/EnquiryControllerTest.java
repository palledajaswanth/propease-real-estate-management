package com.realestate.enquiry.controller;

import com.realestate.enquiry.config.JwtUtil;
import com.realestate.enquiry.config.SecurityConfig;
import com.realestate.enquiry.dto.CreateEnquiryRequest;
import com.realestate.enquiry.entity.Enquiry;
import com.realestate.enquiry.entity.EnquiryStatus;
import com.realestate.enquiry.service.EnquiryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = EnquiryController.class)
@Import({SecurityConfig.class, JwtUtil.class})
class EnquiryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EnquiryService enquiryService;

    @Test
    void createEnquiry_withoutToken_returns401() throws Exception {
        mockMvc.perform(post("/api/enquiries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"propertyId\":1,\"message\":\"Hi\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createEnquiry_customer_returns201() throws Exception {
        Enquiry enquiry = new Enquiry();
        enquiry.setId(5L);
        enquiry.setStatus(EnquiryStatus.NEW);

        when(enquiryService.createEnquiry(eq(5L), any(CreateEnquiryRequest.class))).thenReturn(enquiry);

        var auth = new UsernamePasswordAuthenticationToken(5L, null,
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")));

        mockMvc.perform(post("/api/enquiries")
                        .with(authentication(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"propertyId\":1,\"message\":\"Is flat available?\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("NEW"));
    }

    @Test
    void createEnquiry_agentRole_returns403() throws Exception {
        var auth = new UsernamePasswordAuthenticationToken(2L, null,
                List.of(new SimpleGrantedAuthority("ROLE_AGENT")));

        mockMvc.perform(post("/api/enquiries")
                        .with(authentication(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"propertyId\":1,\"message\":\"Test\"}"))
                .andExpect(status().isForbidden());
    }
}
