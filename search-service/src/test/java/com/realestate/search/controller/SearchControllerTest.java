package com.realestate.search.controller;

import com.realestate.search.config.JwtUtil;
import com.realestate.search.config.SecurityConfig;
import com.realestate.search.dto.PropertyDto;
import com.realestate.search.service.SearchService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = SearchController.class)
@Import({SecurityConfig.class, JwtUtil.class})
class SearchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SearchService searchService;

    @Test
    void search_publicEndpoint_returnsFilteredProperties() throws Exception {
        PropertyDto dto = new PropertyDto();
        dto.setId(1L);
        dto.setTitle("2BHK Flat in Benz Circle");
        dto.setCity("Vijayawada");
        dto.setBhk(2);

        when(searchService.search("Vijayawada", null, "BUY", "APARTMENT", 2, null, null, "newest"))
                .thenReturn(List.of(dto));

        mockMvc.perform(get("/api/search")
                        .param("city", "Vijayawada")
                        .param("listingType", "BUY")
                        .param("propertyType", "APARTMENT")
                        .param("bhk", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].city").value("Vijayawada"))
                .andExpect(jsonPath("$[0].bhk").value(2));
    }
}
