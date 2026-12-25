package com.realestate.user.controller;

import com.realestate.user.config.JwtUtil;
import com.realestate.user.config.SecurityConfig;
import com.realestate.user.entity.UserProfile;
import com.realestate.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = UserController.class)
@Import({SecurityConfig.class, JwtUtil.class})
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Test
    void getMyProfile_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void getMyProfile_authenticatedCustomer_returns200() throws Exception {
        UserProfile profile = new UserProfile();
        profile.setId(5L);
        profile.setEmail("customer1@realestate.com");
        profile.setFullName("Ananya Rao");
        profile.setRole("CUSTOMER");

        when(userService.getById(5L)).thenReturn(profile);

        var auth = new UsernamePasswordAuthenticationToken(5L, null,
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")));

        mockMvc.perform(get("/api/users/me").with(authentication(auth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("customer1@realestate.com"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    void adminStats_customerRole_returns403() throws Exception {
        var auth = new UsernamePasswordAuthenticationToken(5L, null,
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")));

        mockMvc.perform(get("/api/users/admin/stats").with(authentication(auth)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void adminStats_adminRole_returns200() throws Exception {
        when(userService.getUserStatsByRole()).thenReturn(Map.of("CUSTOMER", 2L, "AGENT", 2L, "total", 6L));

        var auth = new UsernamePasswordAuthenticationToken(1L, null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        mockMvc.perform(get("/api/users/admin/stats").with(authentication(auth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.CUSTOMER").value(2));
    }
}
