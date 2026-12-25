package com.realestate.property.controller;

import com.realestate.property.config.JwtUtil;
import com.realestate.property.config.SecurityConfig;
import com.realestate.property.dto.PropertyRequest;
import com.realestate.property.entity.Property;
import com.realestate.property.service.PropertyService;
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

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = PropertyController.class)
@Import({SecurityConfig.class, JwtUtil.class})
class PropertyControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PropertyService propertyService;

    @Test
    void getFeatured_public_returns200() throws Exception {
        Property prop = new Property();
        prop.setId(1L);
        prop.setTitle("2BHK in Benz Circle");
        when(propertyService.getFeaturedProperties()).thenReturn(List.of(prop));

        mockMvc.perform(get("/api/properties/featured"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("2BHK in Benz Circle"));
    }

    @Test
    void createProperty_customerRole_returns403() throws Exception {
        var custAuth = new UsernamePasswordAuthenticationToken(5L, null,
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")));

        mockMvc.perform(post("/api/properties")
                        .with(authentication(custAuth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void createProperty_agentValidPayload_returns201() throws Exception {
        Property saved = new Property();
        saved.setId(21L);
        saved.setTitle("New Villa");
        when(propertyService.createProperty(eq(2L), eq("AGENT"), any(PropertyRequest.class))).thenReturn(saved);

        var agentAuth = new UsernamePasswordAuthenticationToken(2L, null,
                List.of(new SimpleGrantedAuthority("ROLE_AGENT")));

        String body = """
                {
                  "title": "New Villa",
                  "description": "Spacious 3BHK",
                  "propertyType": "VILLA",
                  "listingType": "SALE",
                  "bhk": 3,
                  "areaSqft": 2200,
                  "price": 9500000,
                  "city": "Vijayawada",
                  "locality": "Patamata",
                  "address": "Main St",
                  "pincode": "520010"
                }
                """;

        mockMvc.perform(post("/api/properties")
                        .with(authentication(agentAuth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(21));
    }
}
