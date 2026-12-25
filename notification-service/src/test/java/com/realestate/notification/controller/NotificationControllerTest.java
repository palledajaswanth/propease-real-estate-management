package com.realestate.notification.controller;

import com.realestate.notification.config.JwtUtil;
import com.realestate.notification.config.SecurityConfig;
import com.realestate.notification.entity.Notification;
import com.realestate.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = NotificationController.class)
@Import({SecurityConfig.class, JwtUtil.class})
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NotificationService notificationService;

    @Test
    void getMyNotifications_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/notifications/my"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getMyNotifications_authenticated_returns200() throws Exception {
        Notification n = new Notification();
        n.setId(1L);
        n.setTitle("Site Visit APPROVED");
        when(notificationService.getMyNotifications(5L)).thenReturn(List.of(n));

        var auth = new UsernamePasswordAuthenticationToken(5L, null,
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")));

        mockMvc.perform(get("/api/notifications/my").with(authentication(auth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Site Visit APPROVED"));
    }

    @Test
    void markAllAsRead_authenticated_returns200() throws Exception {
        var auth = new UsernamePasswordAuthenticationToken(5L, null,
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")));

        mockMvc.perform(put("/api/notifications/read-all").with(authentication(auth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("All notifications marked as read"));
        verify(notificationService).markAllAsRead(5L);
    }
}
